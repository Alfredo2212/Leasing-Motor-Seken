package com.motokredit.master.teller.service;

import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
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

  /** COA Kas Teller per user — dipakai semua transaksi Tunai. */
  @Transactional(readOnly = true)
  public Long requireKasTellerCoaId(Long userId) {
    MasterTellerCoaMap row =
        mapRepository
            .findByUserIdAndMappingCode(userId, MasterTellerMappingCodes.KAS_TELLER)
            .orElse(null);
    if (row == null || row.getCoaDebitId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
    }
    return row.getCoaDebitId();
  }

  /** COA Kas Kasanah per user — mutasi Penerimaan/Pengembalian. */
  @Transactional(readOnly = true)
  public Long requireKasKasanahCoaId(Long userId) {
    MasterTellerCoaMap row =
        mapRepository
            .findByUserIdAndMappingCode(userId, MasterTellerMappingCodes.KAS_KASANAH)
            .orElse(null);
    if (row == null || row.getCoaDebitId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
    }
    return row.getCoaDebitId();
  }

  /** Gate mutasi Kas Kasanah ↔ Kas Teller. */
  @Transactional(readOnly = true)
  public void requireCompleteForKasKasanah(Long userId) {
    requireKasTellerCoaId(userId);
    requireKasKasanahCoaId(userId);
  }

  /**
   * Resolve pasangan jurnal Kas Kasanah.
   * Penerimaan: Dr Kas Teller, Cr Kas Kasanah.
   * Pengembalian: Dr Kas Kasanah, Cr Kas Teller.
   * Return {@code [coaDebitId, coaCreditId]}.
   */
  @Transactional(readOnly = true)
  public long[] resolveKasKasanahPair(Long userId, String jenis) {
    requireCompleteForKasKasanah(userId);
    Long kasTeller = requireKasTellerCoaId(userId);
    Long kasKasanah = requireKasKasanahCoaId(userId);
    String j = normalizeKasKasanahJenis(jenis);
    if ("PENERIMAAN".equals(j)) {
      return new long[] {kasTeller, kasKasanah};
    }
    return new long[] {kasKasanah, kasTeller};
  }

  public static String normalizeKasKasanahJenis(String jenis) {
    if (jenis == null || jenis.isBlank()) {
      throw new IllegalArgumentException("Jenis Kas Kasanah wajib (PENERIMAAN atau PENGEMBALIAN).");
    }
    String j = jenis.trim().toUpperCase();
    if ("PENERIMAAN".equals(j) || "PENGEMBALIAN".equals(j)) {
      return j;
    }
    throw new IllegalArgumentException("Jenis Kas Kasanah harus PENERIMAAN atau PENGEMBALIAN.");
  }

  /**
   * Gate setoran: Titipan + Kas Teller wajib; Non Tunai tambahan L4 Setoran Non Tunai.
   * Return mapping Non Tunai (boleh null untuk jalur Tunai).
   */
  @Transactional(readOnly = true)
  public MasterTellerCoaMap requireCompleteForSetoran(Long userId, String metode) {
    requireTitipanNasabahCoaId();
    requireKasTellerCoaId(userId);
    String m = normalizeMetode(metode);
    if ("NON_TUNAI".equals(m)) {
      MasterTellerCoaMap row =
          mapRepository
              .findByUserIdAndMappingCode(userId, MasterTellerMappingCodes.SETORAN_NON_TUNAI)
              .orElse(null);
      if (row == null || !row.isLengkapForCode()) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
      }
      return row;
    }
    return null;
  }

  /**
   * Resolve pasangan postable setoran.
   * NON_TUNAI: Debet = leaf bank (anak L4), Kredit = Titipan Nasabah.
   * TUNAI: Debet = Kas Teller, Kredit = Titipan Nasabah.
   */
  @Transactional(readOnly = true)
  public long[] resolveSetoranPostingPair(
      Long userId, MasterTellerCoaMap nonTunaiMapping, String metode, Long coaBankLeafId) {
    Long titipanId = requireTitipanNasabahCoaId();
    String m = normalizeMetode(metode);
    if ("NON_TUNAI".equals(m)) {
      if (nonTunaiMapping == null || nonTunaiMapping.getCoaDebitId() == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
      }
      Long bankLeaf =
          coaService
              .requireChildLeafOf(
                  nonTunaiMapping.getCoaDebitId(), coaBankLeafId, "Bank non tunai")
              .getId();
      return new long[] {bankLeaf, titipanId};
    }
    return new long[] {requireKasTellerCoaId(userId), titipanId};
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

  /**
   * Gate penarikan: Titipan + Kas Teller wajib; Non Tunai tambahan L4 Penarikan Non Tunai.
   * Return mapping Non Tunai (boleh null untuk jalur Tunai).
   */
  @Transactional(readOnly = true)
  public MasterTellerCoaMap requireCompleteForPenarikan(Long userId, String metode) {
    requireTitipanNasabahCoaId();
    requireKasTellerCoaId(userId);
    String m = normalizeMetode(metode);
    if ("NON_TUNAI".equals(m)) {
      MasterTellerCoaMap row =
          mapRepository
              .findByUserIdAndMappingCode(userId, MasterTellerMappingCodes.PENARIKAN_NON_TUNAI)
              .orElse(null);
      if (row == null || !row.isLengkapForCode()) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
      }
      return row;
    }
    return null;
  }

  /**
   * Resolve pasangan postable penarikan.
   * NON_TUNAI: Debet = Titipan Nasabah, Kredit = leaf bank (anak L4 Penarikan Non Tunai).
   * TUNAI: Debet = Titipan Nasabah, Kredit = Kas Teller.
   */
  @Transactional(readOnly = true)
  public long[] resolvePenarikanPostingPair(
      Long userId, MasterTellerCoaMap nonTunaiMapping, String metode, Long coaBankLeafId) {
    Long titipanId = requireTitipanNasabahCoaId();
    String m = normalizeMetode(metode);
    if ("NON_TUNAI".equals(m)) {
      if (nonTunaiMapping == null || nonTunaiMapping.getCoaCreditId() == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
      }
      Long bankLeaf =
          coaService
              .requireChildLeafOf(
                  nonTunaiMapping.getCoaCreditId(), coaBankLeafId, "Bank non tunai")
              .getId();
      return new long[] {titipanId, bankLeaf};
    }
    return new long[] {titipanId, requireKasTellerCoaId(userId)};
  }

  /** Induk L4 bank untuk Penarikan Non Tunai user — null jika mapping belum lengkap. */
  @Transactional(readOnly = true)
  public Long penarikanNonTunaiBankParentId(Long userId) {
    return mapRepository
        .findByUserIdAndMappingCode(userId, MasterTellerMappingCodes.PENARIKAN_NON_TUNAI)
        .filter(MasterTellerCoaMap::isLengkapForCode)
        .map(MasterTellerCoaMap::getCoaCreditId)
        .orElse(null);
  }

  /** Kas Kasanah leaf per user — null jika belum di-mapping (exclude opsional). */
  @Transactional(readOnly = true)
  public Long kasKasanahCoaIdOrNull(Long userId) {
    return mapRepository
        .findByUserIdAndMappingCode(userId, MasterTellerMappingCodes.KAS_KASANAH)
        .map(MasterTellerCoaMap::getCoaDebitId)
        .orElse(null);
  }

  /** Induk L4 bank untuk Pendapatan Non Tunai — null jika mapping belum lengkap. */
  @Transactional(readOnly = true)
  public Long pendapatanNonTunaiBankParentId(Long userId) {
    return mapRepository
        .findByUserIdAndMappingCode(userId, MasterTellerMappingCodes.PENDAPATAN_NON_TUNAI)
        .filter(MasterTellerCoaMap::isLengkapForCode)
        .map(MasterTellerCoaMap::getCoaDebitId)
        .orElse(null);
  }

  /**
   * Gate pendapatan menurut sumber: TITIPAN (norek) / NON_TUNAI (bank) / TUNAI (kas teller).
   * Return mapping Non Tunai hanya jika channel NON_TUNAI.
   */
  @Transactional(readOnly = true)
  public MasterTellerCoaMap requireCompleteForPendapatan(Long userId, String channel) {
    String ch = normalizePendapatanChannel(channel);
    if ("TITIPAN".equals(ch)) {
      requireTitipanNasabahCoaId();
      return null;
    }
    if ("NON_TUNAI".equals(ch)) {
      MasterTellerCoaMap row =
          mapRepository
              .findByUserIdAndMappingCode(userId, MasterTellerMappingCodes.PENDAPATAN_NON_TUNAI)
              .orElse(null);
      if (row == null || !row.isLengkapForCode()) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
      }
      return row;
    }
    requireKasTellerCoaId(userId);
    return null;
  }

  /**
   * Resolve Debet sumber pendapatan + validasi.
   * Return {@code [coaDebitId]} — kredit = penempatan (dipilih terpisah).
   */
  @Transactional(readOnly = true)
  public Long resolvePendapatanSumberCoaId(
      Long userId,
      MasterTellerCoaMap nonTunaiMapping,
      String channel,
      Long coaBankLeafId) {
    String ch = normalizePendapatanChannel(channel);
    if ("TITIPAN".equals(ch)) {
      return requireTitipanNasabahCoaId();
    }
    if ("NON_TUNAI".equals(ch)) {
      if (nonTunaiMapping == null || nonTunaiMapping.getCoaDebitId() == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
      }
      return coaService
          .requireChildLeafOf(
              nonTunaiMapping.getCoaDebitId(), coaBankLeafId, "Bank non tunai")
          .getId();
    }
    return requireKasTellerCoaId(userId);
  }

  /**
   * Leaf penempatan pendapatan: bebas kecuali Titipan, sumber, Kas Kasanah, dan pohon
   * Penarikan Non Tunai.
   */
  @Transactional(readOnly = true)
  public Long requirePendapatanPenempatanCoaId(
      Long userId, Long sumberCoaId, Long coaPenempatanId) {
    if (coaPenempatanId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA penempatan dana wajib dipilih.");
    }
    coaService.requireLeaf(coaPenempatanId, "Penempatan dana");
    if (isExcludedPendapatanPenempatan(userId, sumberCoaId, coaPenempatanId)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "COA penempatan tidak boleh Titipan Nasabah, COA sumber, Kas Kasanah, atau pohon Penarikan Non Tunai.");
    }
    return coaPenempatanId;
  }

  @Transactional(readOnly = true)
  public boolean isExcludedPendapatanPenempatan(
      Long userId, Long sumberCoaId, Long leafId) {
    if (leafId == null) {
      return true;
    }
    if (sumberCoaId != null && sumberCoaId.equals(leafId)) {
      return true;
    }
    Long titipan = requireGlobal().getTitipanNasabahCoaId();
    if (titipan != null && titipan.equals(leafId)) {
      return true;
    }
    Long kasKasanah = kasKasanahCoaIdOrNull(userId);
    if (kasKasanah != null && kasKasanah.equals(leafId)) {
      return true;
    }
    Long penarikanL4 = penarikanNonTunaiBankParentId(userId);
    if (penarikanL4 != null
        && coaService.collectSelfAndDescendantIds(penarikanL4).contains(leafId)) {
      return true;
    }
    return false;
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listPendapatanPenempatanOptions(Long userId, Long sumberCoaId) {
    return coaService.listLeaves().stream()
        .filter(n -> !isExcludedPendapatanPenempatan(userId, sumberCoaId, n.id()))
        .toList();
  }

  public static String normalizePendapatanChannel(String channel) {
    if (channel == null || channel.isBlank()) {
      throw new IllegalArgumentException("Channel sumber pendapatan wajib.");
    }
    String c = channel.trim().toUpperCase();
    if ("TITIPAN".equals(c) || "TUNAI".equals(c) || "NON_TUNAI".equals(c)) {
      return c;
    }
    throw new IllegalArgumentException("Channel sumber harus TITIPAN, TUNAI, atau NON_TUNAI.");
  }

  /** Infer channel dari pasangan norek + bank (saling eksklusif). */
  public static String inferPendapatanChannel(String norek, Long coaBankLeafId) {
    boolean hasNorek = norek != null && !norek.isBlank();
    boolean hasBank = coaBankLeafId != null;
    if (hasNorek && hasBank) {
      throw new IllegalArgumentException(
          "Sumber dana tidak boleh mengisi norek dan bank sekaligus.");
    }
    if (hasNorek) {
      return "TITIPAN";
    }
    if (hasBank) {
      return "NON_TUNAI";
    }
    return "TUNAI";
  }

  /** Induk L4 bank untuk Biaya Non Tunai — sisi kredit di master; null jika belum lengkap. */
  @Transactional(readOnly = true)
  public Long biayaNonTunaiBankParentId(Long userId) {
    return mapRepository
        .findByUserIdAndMappingCode(userId, MasterTellerMappingCodes.BIAYA_NON_TUNAI)
        .filter(MasterTellerCoaMap::isLengkapForCode)
        .map(MasterTellerCoaMap::getCoaCreditId)
        .orElse(null);
  }

  /**
   * Gate biaya menurut channel penempatan: TITIPAN / NON_TUNAI / TUNAI.
   * Return mapping Non Tunai hanya jika channel NON_TUNAI.
   */
  @Transactional(readOnly = true)
  public MasterTellerCoaMap requireCompleteForBiaya(Long userId, String channel) {
    String ch = normalizeBiayaChannel(channel);
    if ("TITIPAN".equals(ch)) {
      requireTitipanNasabahCoaId();
      return null;
    }
    if ("NON_TUNAI".equals(ch)) {
      MasterTellerCoaMap row =
          mapRepository
              .findByUserIdAndMappingCode(userId, MasterTellerMappingCodes.BIAYA_NON_TUNAI)
              .orElse(null);
      if (row == null || !row.isLengkapForCode()) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
      }
      return row;
    }
    requireKasTellerCoaId(userId);
    return null;
  }

  /**
   * Resolve Kredit channel biaya (penempatan UI): Titipan / bank leaf / Kas Teller.
   */
  @Transactional(readOnly = true)
  public Long resolveBiayaChannelCoaId(
      Long userId,
      MasterTellerCoaMap nonTunaiMapping,
      String channel,
      Long coaBankLeafId) {
    String ch = normalizeBiayaChannel(channel);
    if ("TITIPAN".equals(ch)) {
      return requireTitipanNasabahCoaId();
    }
    if ("NON_TUNAI".equals(ch)) {
      if (nonTunaiMapping == null || nonTunaiMapping.getCoaCreditId() == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_BELUM_DIATUR);
      }
      return coaService
          .requireChildLeafOf(
              nonTunaiMapping.getCoaCreditId(), coaBankLeafId, "Bank non tunai")
          .getId();
    }
    return requireKasTellerCoaId(userId);
  }

  /**
   * Leaf sumber biaya (Debet): bebas kecuali Titipan, channel, Kas Kasanah, dan pohon
   * Setoran Non Tunai.
   */
  @Transactional(readOnly = true)
  public Long requireBiayaSumberCoaId(Long userId, Long channelCoaId, Long coaSumberId) {
    if (coaSumberId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA sumber dana wajib dipilih.");
    }
    coaService.requireLeaf(coaSumberId, "Sumber dana");
    if (isExcludedBiayaSumber(userId, channelCoaId, coaSumberId)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "COA sumber tidak boleh Titipan Nasabah, COA penempatan, Kas Kasanah, atau pohon Setoran Non Tunai.");
    }
    return coaSumberId;
  }

  @Transactional(readOnly = true)
  public boolean isExcludedBiayaSumber(Long userId, Long channelCoaId, Long leafId) {
    if (leafId == null) {
      return true;
    }
    if (channelCoaId != null && channelCoaId.equals(leafId)) {
      return true;
    }
    Long titipan = requireGlobal().getTitipanNasabahCoaId();
    if (titipan != null && titipan.equals(leafId)) {
      return true;
    }
    Long kasKasanah = kasKasanahCoaIdOrNull(userId);
    if (kasKasanah != null && kasKasanah.equals(leafId)) {
      return true;
    }
    Long setoranL4 = nonTunaiBankParentId(userId);
    if (setoranL4 != null
        && coaService.collectSelfAndDescendantIds(setoranL4).contains(leafId)) {
      return true;
    }
    return false;
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listBiayaSumberOptions(Long userId, Long channelCoaId) {
    return coaService.listLeaves().stream()
        .filter(n -> !isExcludedBiayaSumber(userId, channelCoaId, n.id()))
        .toList();
  }

  public static String normalizeBiayaChannel(String channel) {
    if (channel == null || channel.isBlank()) {
      throw new IllegalArgumentException("Channel penempatan biaya wajib.");
    }
    String c = channel.trim().toUpperCase();
    if ("TITIPAN".equals(c) || "TUNAI".equals(c) || "NON_TUNAI".equals(c)) {
      return c;
    }
    throw new IllegalArgumentException("Channel penempatan harus TITIPAN, TUNAI, atau NON_TUNAI.");
  }

  /** Infer channel penempatan biaya dari norek XOR bank (saling eksklusif). */
  public static String inferBiayaChannel(String norek, Long coaBankLeafId) {
    boolean hasNorek = norek != null && !norek.isBlank();
    boolean hasBank = coaBankLeafId != null;
    if (hasNorek && hasBank) {
      throw new IllegalArgumentException(
          "Penempatan dana tidak boleh mengisi norek dan bank sekaligus.");
    }
    if (hasNorek) {
      return "TITIPAN";
    }
    if (hasBank) {
      return "NON_TUNAI";
    }
    return "TUNAI";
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
    try {
      return MasterTellerMappingCodes.normalizeChannelMetode(metode);
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ex.getMessage());
    }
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
