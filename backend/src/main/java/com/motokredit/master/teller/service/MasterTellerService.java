package com.motokredit.master.teller.service;

import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.teller.domain.MasterTellerCoaMap;
import com.motokredit.master.teller.domain.MasterTellerGlobal;
import com.motokredit.master.teller.domain.MasterTellerMappingCodes;
import com.motokredit.master.teller.repo.MasterTellerCoaMapRepository;
import com.motokredit.master.teller.repo.MasterTellerGlobalRepository;
import com.motokredit.master.teller.web.dto.MasterTellerMappingItemResponse;
import com.motokredit.master.teller.web.dto.MasterTellerMappingResponse;
import com.motokredit.master.teller.web.dto.MasterTellerTitipanResponse;
import com.motokredit.master.teller.web.dto.MasterTellerUserOptionResponse;
import com.motokredit.master.teller.web.dto.UpdateMasterTellerMappingItem;
import com.motokredit.master.teller.web.dto.UpdateMasterTellerMappingRequest;
import com.motokredit.master.teller.web.dto.UpdateMasterTellerTitipanRequest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Master Teller — mapping per user + Titipan Nasabah global.
 * Jurnal AUTO = Module 6.3.
 */
@Service
public class MasterTellerService {

  public static final String MSG_COA_BELUM_DIATUR = "COA Belum diatur";

  private final MasterTellerCoaMapRepository mapRepository;
  private final MasterTellerGlobalRepository globalRepository;
  private final ChartOfAccountRepository coaRepository;
  private final CoaService coaService;
  private final UserAccountRepository userAccountRepository;

  public MasterTellerService(
      MasterTellerCoaMapRepository mapRepository,
      MasterTellerGlobalRepository globalRepository,
      ChartOfAccountRepository coaRepository,
      CoaService coaService,
      UserAccountRepository userAccountRepository) {
    this.mapRepository = mapRepository;
    this.globalRepository = globalRepository;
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

  @Transactional(readOnly = true)
  public MasterTellerTitipanResponse getTitipanNasabah() {
    return toTitipanResponse(requireGlobal());
  }

  @Transactional
  public MasterTellerTitipanResponse updateTitipanNasabah(
      Long actorUserId, UpdateMasterTellerTitipanRequest request) {
    MasterTellerGlobal row = requireGlobal();
    Long coaId =
        request == null || request.titipanNasabahCoaId() == null
            ? null
            : coaService.requireLeaf(request.titipanNasabahCoaId(), "Titipan Nasabah").getId();
    row.setTitipanNasabahCoaId(coaId);
    row.setUpdatedBy(actorUserId);
    row.touchUpdatedAt();
    globalRepository.save(row);
    if (coaId != null) {
      coaService.markUsed(coaId);
    }
    return toTitipanResponse(row);
  }

  /** COA Titipan Nasabah global — wajib untuk setoran/penarikan/pemindahbukuan. */
  @Transactional(readOnly = true)
  public Long requireTitipanNasabahCoaId() {
    Long id = requireGlobal().getTitipanNasabahCoaId();
    if (id == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
    }
    return id;
  }

  @Transactional
  public MasterTellerMappingResponse getForUser(Long userId) {
    UserAccount user = requireUser(userId);
    ensureRows(userId);
    return toResponse(user);
  }

  /**
   * Gate setoran TUNAI/NON_TUNAI — mapping sisi master + Titipan Nasabah global wajib lengkap.
   * Alias metode TRANSFER = NON_TUNAI (histori lama).
   */
  @Transactional(readOnly = true)
  public MasterTellerCoaMap requireCompleteForSetoran(Long userId, String metode) {
    requireTitipanNasabahCoaId();
    String code = MasterTellerMappingCodes.forSetoranMetode(normalizeMetode(metode));
    MasterTellerCoaMap row = mapRepository.findByUserIdAndMappingCode(userId, code).orElse(null);
    if (row == null || !row.isLengkapForCode()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
    }
    return row;
  }

  /**
   * Resolve pasangan postable untuk jurnal setoran.
   * NON_TUNAI/TRANSFER: Debet = leaf bank (anak L4 mapping), Kredit = Titipan Nasabah global.
   * TUNAI: Debet = leaf mapping, Kredit = Titipan Nasabah global.
   */
  @Transactional(readOnly = true)
  public long[] resolveSetoranPostingPair(
      MasterTellerCoaMap mapping, String metode, Long coaBankLeafId) {
    Long titipanId = requireTitipanNasabahCoaId();
    String m = normalizeMetode(metode);
    if ("NON_TUNAI".equals(m) || "TRANSFER".equals(m)) {
      Long bankLeaf =
          coaService
              .requireChildLeafOf(mapping.getCoaDebitId(), coaBankLeafId, "Bank non tunai")
              .getId();
      return new long[] {bankLeaf, titipanId};
    }
    return new long[] {mapping.getCoaDebitId(), titipanId};
  }

  /** Induk L4 bank untuk Setoran Non Tunai user — null jika mapping belum lengkap. */
  @Transactional(readOnly = true)
  public Long nonTunaiBankParentId(Long userId) {
    return mapRepository
        .findByUserIdAndMappingCode(userId, MasterTellerMappingCodes.SETORAN_NON_TUNAI)
        .filter(MasterTellerCoaMap::isLengkapForCode)
        .map(MasterTellerCoaMap::getCoaDebitId)
        .orElse(null);
  }

  /** @deprecated gunakan {@link #nonTunaiBankParentId(Long)} */
  @Transactional(readOnly = true)
  public Long transferBankParentId(Long userId) {
    return nonTunaiBankParentId(userId);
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
      boolean debitReq = MasterTellerMappingCodes.debitRequired(code);
      boolean creditReq = MasterTellerMappingCodes.creditRequired(code);
      if (!debitReq && item.coaDebitId() != null) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Mapping " + MasterTellerMappingCodes.labelOf(code) + " tidak mengisi COA Debet di master.");
      }
      if (!creditReq && item.coaCreditId() != null) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Mapping "
                + MasterTellerMappingCodes.labelOf(code)
                + " tidak mengisi COA Kredit di master.");
      }
      row.setCoaDebitId(
          debitReq
              ? resolveSideOrNull(
                  item.coaDebitId(),
                  "Debet " + code,
                  MasterTellerMappingCodes.debitAllowsParent(code))
              : null);
      row.setCoaCreditId(
          creditReq
              ? resolveSideOrNull(
                  item.coaCreditId(),
                  "Kredit " + code,
                  MasterTellerMappingCodes.creditAllowsParent(code))
              : null);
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

  private MasterTellerGlobal requireGlobal() {
    return globalRepository
        .findById(MasterTellerGlobal.SINGLETON_ID)
        .orElseGet(
            () -> {
              MasterTellerGlobal created = new MasterTellerGlobal();
              created.setId(MasterTellerGlobal.SINGLETON_ID);
              return globalRepository.save(created);
            });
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
    if ("TRANSFER".equals(m)) {
      return "TRANSFER";
    }
    if ("NON_TUNAI".equals(m)) {
      return "NON_TUNAI";
    }
    if ("TUNAI".equals(m)) {
      return "TUNAI";
    }
    throw new ApiException(
        HttpStatus.BAD_REQUEST, "Metode pembayaran harus TUNAI atau NON_TUNAI.");
  }

  private Long resolveSideOrNull(Long coaId, String label, boolean allowsParent) {
    if (coaId == null) {
      return null;
    }
    if (allowsParent) {
      return coaService.requireLevel4Parent(coaId, label).getId();
    }
    return coaService.requireLeaf(coaId, label).getId();
  }

  private MasterTellerTitipanResponse toTitipanResponse(MasterTellerGlobal row) {
    Long coaId = row.getTitipanNasabahCoaId();
    return new MasterTellerTitipanResponse(
        coaId, labelOf(coaId), row.isTitipanLengkap(), row.getUpdatedAt());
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
      boolean lengkap = MasterTellerMappingCodes.isLengkap(code, debitId, creditId);
      items.add(
          new MasterTellerMappingItemResponse(
              code,
              MasterTellerMappingCodes.labelOf(code),
              debitId,
              labelOf(debitId),
              creditId,
              labelOf(creditId),
              MasterTellerMappingCodes.debitRequired(code),
              MasterTellerMappingCodes.creditRequired(code),
              MasterTellerMappingCodes.debitAllowsParent(code),
              MasterTellerMappingCodes.creditAllowsParent(code),
              MasterTellerMappingCodes.debitUsesGlobalTitipan(code),
              MasterTellerMappingCodes.creditUsesGlobalTitipan(code),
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
