package com.motokredit.master.teller.service;

import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.teller.domain.MasterTellerCoaMap;
import com.motokredit.master.teller.domain.MasterTellerMappingCodes;
import com.motokredit.master.teller.repo.MasterTellerCoaMapRepository;
import com.motokredit.master.teller.web.dto.MasterTellerMappingItemResponse;
import com.motokredit.master.teller.web.dto.MasterTellerMappingResponse;
import com.motokredit.master.teller.web.dto.MasterTellerUserOptionResponse;
import com.motokredit.master.teller.web.dto.UpdateMasterTellerMappingItem;
import com.motokredit.master.teller.web.dto.UpdateMasterTellerMappingRequest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Section 4A.1.2 — Master Teller mapping per user.
 * Phase 6.2.1 — {@link CoaService#markUsed} saat simpan (aturan hapus COA).
 * Jurnal AUTO = Module 6.3.
 */
@Service
public class MasterTellerService {

  public static final String MSG_COA_BELUM_DIATUR = "COA Belum diatur";

  private final MasterTellerCoaMapRepository mapRepository;
  private final ChartOfAccountRepository coaRepository;
  private final CoaService coaService;
  private final UserAccountRepository userAccountRepository;

  public MasterTellerService(
      MasterTellerCoaMapRepository mapRepository,
      ChartOfAccountRepository coaRepository,
      CoaService coaService,
      UserAccountRepository userAccountRepository) {
    this.mapRepository = mapRepository;
    this.coaRepository = coaRepository;
    this.coaService = coaService;
    this.userAccountRepository = userAccountRepository;
  }

  @Transactional(readOnly = true)
  public List<MasterTellerUserOptionResponse> listUsers() {
    return userAccountRepository.findAll().stream()
        .sorted(
            (a, b) -> {
              int byName = a.getFullName().compareToIgnoreCase(b.getFullName());
              return byName != 0 ? byName : a.getUsername().compareToIgnoreCase(b.getUsername());
            })
        .map(
            u ->
                new MasterTellerUserOptionResponse(
                    u.getId(), u.getUsername(), u.getFullName(), u.isActive()))
        .toList();
  }

  @Transactional
  public MasterTellerMappingResponse getForUser(Long userId) {
    UserAccount user = requireUser(userId);
    ensureRows(userId);
    return toResponse(user);
  }

  /**
   * Gate setoran TUNAI/TRANSFER — mapping Dr+Cr user login wajib lengkap.
   * Pesan wajib mengandung "COA Belum diatur".
   */
  @Transactional(readOnly = true)
  public MasterTellerCoaMap requireCompleteForSetoran(Long userId, String metode) {
    String code = MasterTellerMappingCodes.forSetoranMetode(normalizeMetode(metode));
    MasterTellerCoaMap row =
        mapRepository
            .findByUserIdAndMappingCode(userId, code)
            .orElse(null);
    if (row == null || !row.isComplete()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
    }
    return row;
  }

  /**
   * Gate pelunasan dipercepat — 4 pasangan PELUNASAN_* wajib lengkap.
   * Pesan wajib mengandung "COA Belum diatur".
   */
  @Transactional(readOnly = true)
  public Map<String, MasterTellerCoaMap> requireCompleteForPelunasan(Long userId) {
    Map<String, MasterTellerCoaMap> out = new HashMap<>();
    for (String code :
        List.of(
            MasterTellerMappingCodes.PELUNASAN_POKOK,
            MasterTellerMappingCodes.PELUNASAN_BUNGA,
            MasterTellerMappingCodes.PELUNASAN_PENALTY,
            MasterTellerMappingCodes.PELUNASAN_DENDA)) {
      MasterTellerCoaMap row =
          mapRepository.findByUserIdAndMappingCode(userId, code).orElse(null);
      if (row == null || !row.isComplete()) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
      }
      out.put(code, row);
    }
    return out;
  }

  @Transactional
  public MasterTellerMappingResponse update(
      Long userId, Long actorUserId, UpdateMasterTellerMappingRequest request) {
    UserAccount user = requireUser(userId);
    ensureRows(userId);

    if (request == null || request.mappings() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request mapping Master Teller wajib diisi.");
    }

    Map<String, MasterTellerCoaMap> byCode = new HashMap<>();
    for (MasterTellerCoaMap row : mapRepository.findByUserIdOrderByMappingCodeAsc(userId)) {
      byCode.put(row.getMappingCode(), row);
    }

    for (UpdateMasterTellerMappingItem item : request.mappings()) {
      if (item == null || item.mappingCode() == null || item.mappingCode().isBlank()) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Kode mapping wajib diisi.");
      }
      String code = item.mappingCode().trim();
      if (!MasterTellerMappingCodes.ALL.contains(code)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Kode mapping tidak dikenal: " + code);
      }
      MasterTellerCoaMap row = byCode.get(code);
      if (row == null) {
        throw new ApiException(
            HttpStatus.INTERNAL_SERVER_ERROR, "Baris mapping " + code + " belum diinisialisasi.");
      }
      row.setCoaDebitId(resolveLeafOrNull(item.coaDebitId(), "Debet " + code));
      row.setCoaCreditId(resolveLeafOrNull(item.coaCreditId(), "Kredit " + code));
      row.setUpdatedBy(actorUserId);
      row.touchUpdatedAt();
      coaService.markUsed(row.getCoaDebitId());
      coaService.markUsed(row.getCoaCreditId());
      mapRepository.save(row);
    }

    return toResponse(user);
  }

  private void ensureRows(Long userId) {
    for (String code : MasterTellerMappingCodes.ALL) {
      if (mapRepository.findByUserIdAndMappingCode(userId, code).isEmpty()) {
        MasterTellerCoaMap row = new MasterTellerCoaMap();
        row.setUserId(userId);
        row.setMappingCode(code);
        mapRepository.save(row);
      }
    }
  }

  private UserAccount requireUser(Long userId) {
    return userAccountRepository
        .findById(userId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User tidak ditemukan."));
  }

  private String normalizeMetode(String metode) {
    if (metode == null || metode.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Metode pembayaran wajib dipilih.");
    }
    String m = metode.trim().toUpperCase();
    if (!"TUNAI".equals(m) && !"TRANSFER".equals(m)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Metode pembayaran harus TUNAI atau TRANSFER.");
    }
    return m;
  }

  private Long resolveLeafOrNull(Long coaId, String label) {
    if (coaId == null) {
      return null;
    }
    return coaService.requireLeaf(coaId, label).getId();
  }

  private MasterTellerMappingResponse toResponse(UserAccount user) {
    List<MasterTellerMappingItemResponse> items = new ArrayList<>();
    Instant latest = null;
    Map<String, MasterTellerCoaMap> byCode = new HashMap<>();
    for (MasterTellerCoaMap row : mapRepository.findByUserIdOrderByMappingCodeAsc(user.getId())) {
      byCode.put(row.getMappingCode(), row);
      if (latest == null || row.getUpdatedAt().isAfter(latest)) {
        latest = row.getUpdatedAt();
      }
    }
    for (String code : MasterTellerMappingCodes.ALL) {
      MasterTellerCoaMap row = byCode.get(code);
      Long debitId = row == null ? null : row.getCoaDebitId();
      Long creditId = row == null ? null : row.getCoaCreditId();
      boolean lengkap = debitId != null && creditId != null;
      items.add(
          new MasterTellerMappingItemResponse(
              code,
              MasterTellerMappingCodes.labelOf(code),
              debitId,
              labelOf(debitId),
              creditId,
              labelOf(creditId),
              lengkap));
    }
    return new MasterTellerMappingResponse(
        user.getId(),
        user.getUsername(),
        user.getFullName(),
        items,
        latest == null ? Instant.now() : latest);
  }

  private String labelOf(Long coaId) {
    if (coaId == null) {
      return null;
    }
    return coaRepository
        .findById(coaId)
        .map(c -> c.getKode() + " — " + c.getNama())
        .orElse(null);
  }
}
