package com.motokredit.transaksi.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.LimitJenisCodes;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalPreviewHelper;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.otorisasi.domain.OtorisasiJalur;
import com.motokredit.otorisasi.domain.OtorisasiKeputusan;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.domain.OtorisasiSnapshot;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import com.motokredit.otorisasi.service.OtorisasiAuthorizedByResolver;
import com.motokredit.otorisasi.service.OtorisasiKandidatService;
import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.transaksi.domain.TransaksiKasKasanah;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.repo.TransaksiKasKasanahRepository;
import com.motokredit.transaksi.web.dto.CreateTransaksiKasKasanahRequest;
import com.motokredit.transaksi.web.dto.TransaksiKasKasanahMutationResponse;
import com.motokredit.transaksi.web.dto.TransaksiKasKasanahResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import com.motokredit.auth.password.PasswordAuthGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mutasi Kas Kasanah ↔ Kas Teller. Overlimit → OTOR_TRANSAKSI + limitJenis=KAS_KASANAH.
 * PENERIMAAN dicek saldo Kas Kasanah; PENGEMBALIAN dicek saldo Kas Teller (create/Setuju).
 *
 * <p>PHASE 13.10 — kedua sisi kas tag home teller; 2 baris tanpa RAK (Cabang §13.10).
 */
@Service
public class TransaksiKasKasanahService {

  private final TransaksiKasKasanahRepository repository;
  private final MasterTransaksiService masterTransaksiService;
  private final HakLimitService hakLimitService;
  private final OtorisasiKandidatService kandidatService;
  private final OtorisasiRequestRepository requestRepository;
  private final OtorisasiSnapshotRepository snapshotRepository;
  private final UserAccountRepository userAccountRepository;
  private final PasswordAuthGuard passwordAuthGuard;
  private final ObjectMapper objectMapper;
  private final SystemDateService systemDateService;
  private final JurnalService jurnalService;
  private final JurnalPreviewHelper jurnalPreviewHelper;
  private final OtorisasiAuthorizedByResolver authorizedByResolver;
  private final CabangTrxJurnalService cabangTrxJurnalService;

  public TransaksiKasKasanahService(
      TransaksiKasKasanahRepository repository,
      MasterTransaksiService masterTransaksiService,
      HakLimitService hakLimitService,
      OtorisasiKandidatService kandidatService,
      OtorisasiRequestRepository requestRepository,
      OtorisasiSnapshotRepository snapshotRepository,
      UserAccountRepository userAccountRepository,
      PasswordAuthGuard passwordAuthGuard,
      ObjectMapper objectMapper,
      SystemDateService systemDateService,
      JurnalService jurnalService,
      JurnalPreviewHelper jurnalPreviewHelper,
      OtorisasiAuthorizedByResolver authorizedByResolver,
      CabangTrxJurnalService cabangTrxJurnalService) {
    this.repository = repository;
    this.masterTransaksiService = masterTransaksiService;
    this.hakLimitService = hakLimitService;
    this.kandidatService = kandidatService;
    this.requestRepository = requestRepository;
    this.snapshotRepository = snapshotRepository;
    this.userAccountRepository = userAccountRepository;
    this.passwordAuthGuard = passwordAuthGuard;
    this.objectMapper = objectMapper;
    this.systemDateService = systemDateService;
    this.jurnalService = jurnalService;
    this.jurnalPreviewHelper = jurnalPreviewHelper;
    this.authorizedByResolver = authorizedByResolver;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
  }

  @Transactional(readOnly = true)
  public List<TransaksiKasKasanahResponse> listHistori(Long tellerUserId) {
    return repository
        .findByUserTransaksiIdAndTanggalTransaksiOrderByCreatedAtDesc(tellerUserId, systemDate())
        .stream()
        .map(this::toResponse)
        .toList();
  }

  @Transactional
  public TransaksiKasKasanahMutationResponse create(
      UserAccount teller, CreateTransaksiKasKasanahRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request Kas Kasanah wajib diisi.");
    }
    String keterangan = request.keterangan() == null ? "" : request.keterangan().trim();
    if (keterangan.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Keterangan wajib diisi.");
    }

    String jenis;
    try {
      jenis = MasterTransaksiService.normalizeKasKasanahJenis(request.jenis());
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    BigDecimal nominal = normalizeNominal(request.nominal());
    if (TransaksiKasKasanah.JENIS_PENERIMAAN.equals(jenis)) {
      masterTransaksiService.requireSaldoKasKasanahCukup(teller.getId(), nominal);
    } else if (TransaksiKasKasanah.JENIS_PENGEMBALIAN.equals(jenis)) {
      masterTransaksiService.requireSaldoKasTellerCukup(teller.getId(), nominal);
    }
    long[] pair = masterTransaksiService.resolveKasKasanahPair(teller.getId(), jenis);
    Long coaDebitId = pair[0];
    Long coaCreditId = pair[1];
    String txnCode = txnCodeOf(jenis);

    if (!needsOtorisasi(teller.getId(), nominal)) {
      TransaksiKasKasanahResponse movement =
          postPosted(teller.getId(), jenis, txnCode, nominal, keterangan, coaDebitId, coaCreditId, null);
      return TransaksiKasKasanahMutationResponse.posted(
          "Transaksi Kas Kasanah berhasil dicatat.", movement);
    }

    if (request.assigneeUserId() == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nominal melebihi limit transaksi. Pilih tukang otor.");
    }

    UserAccount assignee = requireKandidatAssignee(request.assigneeUserId(), nominal);
    String jalur = normalizeJalur(request.jalur());

    if (OtorisasiJalur.REMOTE.equals(jalur)) {
      OtorisasiRequest saved =
          createRequest(
              OtorisasiRequestStatus.MENUNGGU,
              OtorisasiJalur.REMOTE,
              teller,
              assignee,
              nominal,
              jenis,
              txnCode,
              keterangan,
              null);
      return TransaksiKasKasanahMutationResponse.menunggu(
          "Permintaan otorisasi Kas Kasanah berhasil dikirim.", toRequestResponse(saved));
    }

    verifyAssigneePassword(assignee, request.password());
    Instant now = Instant.now();
    OtorisasiRequest saved =
        createRequest(
            OtorisasiRequestStatus.DISETUJUI,
            OtorisasiJalur.MEJA,
            teller,
            assignee,
            nominal,
            jenis,
            txnCode,
            keterangan,
            now);
    writeSnapshot(saved, OtorisasiKeputusan.SETUJU, teller.getId(), assignee.getId(), null);

    TransaksiKasKasanahResponse movement =
        postPosted(
            teller.getId(), jenis, txnCode, nominal, keterangan, coaDebitId, coaCreditId, saved.getId());
    return TransaksiKasKasanahMutationResponse.posted(
        "Otorisasi langsung berhasil (Setuju). Kas Kasanah POSTED.", movement);
  }

  @Transactional
  public TransaksiKasKasanahResponse applyOtorSetuju(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    String jenis;
    try {
      jenis = MasterTransaksiService.normalizeKasKasanahJenis(stringVal(payload, "jenisKas"));
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.CONFLICT, ex.getMessage());
    }
    BigDecimal nominal = normalizeNominal(decimalVal(payload, "nominal"));
    String keterangan = stringVal(payload, "keterangan");
    if (keterangan == null || keterangan.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Kas Kasanah tidak punya keterangan.");
    }
    String txnCode = stringVal(payload, "txnCode");
    if (txnCode == null || txnCode.isBlank()) {
      txnCode = txnCodeOf(jenis);
    }

    Long pengajuId = req.getUserPengajuId();
    if (TransaksiKasKasanah.JENIS_PENERIMAAN.equals(jenis)) {
      masterTransaksiService.requireSaldoKasKasanahCukup(pengajuId, nominal);
    } else if (TransaksiKasKasanah.JENIS_PENGEMBALIAN.equals(jenis)) {
      masterTransaksiService.requireSaldoKasTellerCukup(pengajuId, nominal);
    }
    long[] pair = masterTransaksiService.resolveKasKasanahPair(pengajuId, jenis);
    return postPosted(
        pengajuId,
        jenis,
        txnCode,
        nominal,
        keterangan.trim(),
        pair[0],
        pair[1],
        req.getId());
  }

  /** Dry-run jurnal Kas Kasanah dari snapshot otor — tanpa cek saldo / POST / GL. */
  @Transactional(readOnly = true)
  public List<JurnalPreviewHelper.PreviewLine> previewJurnalFromOtor(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    String jenis;
    try {
      jenis = MasterTransaksiService.normalizeKasKasanahJenis(stringVal(payload, "jenisKas"));
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.CONFLICT, ex.getMessage());
    }
    BigDecimal nominal = normalizeNominal(decimalVal(payload, "nominal"));
    String keterangan = stringVal(payload, "keterangan");
    if (keterangan == null || keterangan.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Kas Kasanah tidak punya keterangan.");
    }
    String txnCode = stringVal(payload, "txnCode");
    if (txnCode == null || txnCode.isBlank()) {
      txnCode = txnCodeOf(jenis);
    }
    long[] pair = masterTransaksiService.resolveKasKasanahPair(req.getUserPengajuId(), jenis);
    UserAccount pengaju = userAccountRepository.findById(req.getUserPengajuId()).orElse(null);
    String home =
        pengaju == null ? null : cabangTrxJurnalService.resolveHomePoster(pengaju);
    return new ArrayList<>(
        jurnalPreviewHelper.fromPair(
            pair[0],
            pair[1],
            nominal,
            TransaksiTxnCodes.labelOf(txnCode),
            keterangan.trim(),
            JournalEventTypes.TRANSAKSI_KAS_KASANAH,
            "KAS_KASANAH",
            false,
            home == null || home.isBlank() ? null : home.trim()));
  }

  @Transactional(readOnly = true)
  public boolean needsOtorisasi(Long tellerUserId, BigDecimal nominal) {
    UserLimitsDto lim = hakLimitService.resolveLimits(tellerUserId);
    BigDecimal limit = lim.limitKasKasanah();
    if (limit == null) {
      return true;
    }
    return nominal.compareTo(limit) > 0;
  }

  private TransaksiKasKasanahResponse postPosted(
      Long userTransaksiId,
      String jenis,
      String txnCode,
      BigDecimal nominal,
      String keteranganUser,
      Long coaDebitId,
      Long coaCreditId,
      Long otorisasiRequestId) {
    TransaksiKasKasanah row = new TransaksiKasKasanah();
    row.setUserTransaksiId(userTransaksiId);
    row.setJenis(jenis);
    row.setTxnCode(txnCode);
    row.setNominal(nominal);
    row.setKeterangan(keteranganUser);
    row.setTanggalTransaksi(systemDate());
    row.setStatus(TransaksiKasKasanah.STATUS_POSTED);
    row.setCoaDebitId(coaDebitId);
    row.setCoaCreditId(coaCreditId);
    row.setOtorisasiRequestId(otorisasiRequestId);
    TransaksiKasKasanah saved = repository.save(row);

    saved.setKodeTransaksi(
        TransaksiTxnKodeHelper.assignUnique(
            txnCode, saved.getCreatedAt(), saved.getId(), repository::existsByKodeTransaksi));
    saved = repository.save(saved);

    UserAccount teller =
        userAccountRepository
            .findById(userTransaksiId)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.BAD_REQUEST, "User transaksi Kas Kasanah tidak ditemukan."));
    String homeCabang = cabangTrxJurnalService.resolveHomePoster(teller);
    cabangTrxJurnalService.assertCabangSiapUntukTag(homeCabang);

    String ketSistem = TransaksiTxnCodes.labelOf(txnCode);
    jurnalService.postPair(
        systemDate(),
        JournalEventTypes.TRANSAKSI_KAS_KASANAH,
        ketSistem,
        keteranganUser,
        coaDebitId,
        coaCreditId,
        nominal,
        JournalEventTypes.SRC_TRANSAKSI_KAS_KASANAH,
        saved.getId(),
        null,
        null,
        userTransaksiId,
        authorizedByResolver.resolveAuthorizedByUserId(otorisasiRequestId),
        false,
        homeCabang);

    return toResponse(saved);
  }

  private static String txnCodeOf(String jenis) {
    if (TransaksiKasKasanah.JENIS_PENERIMAAN.equals(jenis)) {
      return TransaksiTxnCodes.KAS_KASANAH_PENERIMAAN;
    }
    return TransaksiTxnCodes.KAS_KASANAH_PENGEMBALIAN;
  }

  private OtorisasiRequest createRequest(
      String status,
      String jalur,
      UserAccount pengaju,
      UserAccount assignee,
      BigDecimal nominal,
      String jenis,
      String txnCode,
      String keterangan,
      Instant decidedAt) {
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.OTOR_TRANSAKSI);
    req.setStatus(status);
    req.setJalur(jalur);
    req.setLoanContractId(null);
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setSnapshotRingkas(
        buildSnapshotRingkas(pengaju, assignee, nominal, jenis, txnCode, keterangan));
    if (decidedAt != null) {
      req.setDecidedAt(decidedAt);
    }
    return requestRepository.save(req);
  }

  private void writeSnapshot(
      OtorisasiRequest req, String keputusan, Long pengajuId, Long otorId, String catatan) {
    OtorisasiSnapshot snap = new OtorisasiSnapshot();
    snap.setOtorisasiRequestId(req.getId());
    snap.setKeputusan(keputusan);
    snap.setUserPengajuId(pengajuId);
    snap.setUserOtorId(otorId);
    snap.setCatatan(catatan);
    snap.setPayloadJson(req.getSnapshotRingkas() != null ? req.getSnapshotRingkas() : "{}");
    snapshotRepository.save(snap);
  }

  private String buildSnapshotRingkas(
      UserAccount pengaju,
      UserAccount assignee,
      BigDecimal nominal,
      String jenis,
      String txnCode,
      String keterangan) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("jenis", HakOtorisasiCodes.OTOR_TRANSAKSI);
    map.put("limitJenis", LimitJenisCodes.KAS_KASANAH);
    map.put("jenisKas", jenis);
    map.put("txnCode", txnCode);
    map.put("nominal", nominal);
    map.put("keterangan", keterangan);
    map.put("tanggalSistem", systemDate().toString());
    if (pengaju != null) {
      map.put("pengajuId", pengaju.getId());
      map.put("pengajuUsername", pengaju.getUsername());
      map.put("pengajuNama", pengaju.getFullName());
    }
    if (assignee != null) {
      map.put("assigneeId", assignee.getId());
      map.put("assigneeUsername", assignee.getUsername());
      map.put("assigneeNama", assignee.getFullName());
    }
    try {
      return objectMapper.writeValueAsString(map);
    } catch (JsonProcessingException e) {
      return "{\"limitJenis\":\"KAS_KASANAH\",\"jenis\":\"" + jenis + "\"}";
    }
  }

  private Map<String, Object> parseSnapshot(String json) {
    if (json == null || json.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Kas Kasanah kosong; tidak bisa Setuju.");
    }
    try {
      return objectMapper.readValue(json, new TypeReference<>() {});
    } catch (JsonProcessingException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Kas Kasanah tidak valid.");
    }
  }

  private static String stringVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    return v == null ? null : String.valueOf(v);
  }

  private static BigDecimal decimalVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Kas Kasanah tidak punya " + key + ".");
    }
    if (v instanceof BigDecimal bd) {
      return bd;
    }
    if (v instanceof Number n) {
      return BigDecimal.valueOf(n.doubleValue());
    }
    return new BigDecimal(String.valueOf(v));
  }

  private UserAccount requireKandidatAssignee(Long assigneeUserId, BigDecimal nominal) {
    if (!kandidatService.isKandidatDenganLimit(
        assigneeUserId, HakOtorisasiCodes.OTOR_TRANSAKSI, nominal, LimitJenisCodes.KAS_KASANAH)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "User bukan kandidat otorisasi transaksi dengan limit Kas Kasanah mencukupi.");
    }
    return userAccountRepository
        .findById(assigneeUserId)
        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "User assignee tidak ditemukan."));
  }

  private void verifyAssigneePassword(UserAccount assignee, String password) {
    passwordAuthGuard.requirePassword(
        assignee,
        password,
        "Password tukang otor wajib diisi.",
        "Password tukang otor salah.");
  }

  private String normalizeJalur(String jalur) {
    if (jalur == null || jalur.isBlank()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Jalur otorisasi wajib diisi (REMOTE atau MEJA).");
    }
    String j = jalur.trim().toUpperCase();
    if (!OtorisasiJalur.REMOTE.equals(j) && !OtorisasiJalur.MEJA.equals(j)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Jalur otorisasi harus REMOTE atau MEJA.");
    }
    return j;
  }

  private BigDecimal normalizeNominal(BigDecimal nominal) {
    if (nominal == null || nominal.compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nominal harus lebih dari 0.");
    }
    return nominal.setScale(2, RoundingMode.HALF_UP);
  }

  private LocalDate systemDate() {
    return systemDateService.current();
  }

  private OtorisasiRequestResponse toRequestResponse(OtorisasiRequest r) {
    return new OtorisasiRequestResponse(
        r.getId(),
        r.getJenis(),
        r.getStatus(),
        r.getJalur(),
        r.getLoanContractId(),
        r.getUserPengajuId(),
        r.getAssigneeUserId(),
        r.getKeterangan(),
        r.getCreatedAt(),
        r.getDecidedAt(),
        r.isViaEdge());
  }

  private TransaksiKasKasanahResponse toResponse(TransaksiKasKasanah r) {
    return new TransaksiKasKasanahResponse(
        r.getId(),
        r.getJenis(),
        r.getTxnCode(),
        r.getNominal(),
        r.getKeterangan(),
        r.getTanggalTransaksi(),
        r.getStatus(),
        r.getCoaDebitId(),
        r.getCoaCreditId(),
        r.getKodeTransaksi(),
        r.getCreatedAt());
  }
}
