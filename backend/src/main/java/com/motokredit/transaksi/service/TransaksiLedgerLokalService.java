package com.motokredit.transaksi.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.LimitJenisCodes;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.otorisasi.domain.OtorisasiJalur;
import com.motokredit.otorisasi.domain.OtorisasiKeputusan;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.domain.OtorisasiSnapshot;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import com.motokredit.otorisasi.service.OtorisasiKandidatService;
import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.transaksi.domain.TransaksiLedgerLokal;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalRepository;
import com.motokredit.transaksi.web.dto.CreateTransaksiLedgerLokalRequest;
import com.motokredit.transaksi.web.dto.TransaksiLedgerLokalMutationResponse;
import com.motokredit.transaksi.web.dto.TransaksiLedgerLokalResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Jurnal lokal Dr/Cr COA leaf (tanpa rekening kredit). Overlimit → OTOR_TRANSAKSI +
 * limitJenis=LEDGER.
 */
@Service
public class TransaksiLedgerLokalService {

  private final TransaksiLedgerLokalRepository repository;
  private final CoaService coaService;
  private final HakLimitService hakLimitService;
  private final OtorisasiKandidatService kandidatService;
  private final OtorisasiRequestRepository requestRepository;
  private final OtorisasiSnapshotRepository snapshotRepository;
  private final UserAccountRepository userAccountRepository;
  private final PasswordEncoder passwordEncoder;
  private final ObjectMapper objectMapper;
  private final SystemDateService systemDateService;
  private final JurnalService jurnalService;

  public TransaksiLedgerLokalService(
      TransaksiLedgerLokalRepository repository,
      CoaService coaService,
      HakLimitService hakLimitService,
      OtorisasiKandidatService kandidatService,
      OtorisasiRequestRepository requestRepository,
      OtorisasiSnapshotRepository snapshotRepository,
      UserAccountRepository userAccountRepository,
      PasswordEncoder passwordEncoder,
      ObjectMapper objectMapper,
      SystemDateService systemDateService,
      JurnalService jurnalService) {
    this.repository = repository;
    this.coaService = coaService;
    this.hakLimitService = hakLimitService;
    this.kandidatService = kandidatService;
    this.requestRepository = requestRepository;
    this.snapshotRepository = snapshotRepository;
    this.userAccountRepository = userAccountRepository;
    this.passwordEncoder = passwordEncoder;
    this.objectMapper = objectMapper;
    this.systemDateService = systemDateService;
    this.jurnalService = jurnalService;
  }

  @Transactional(readOnly = true)
  public List<TransaksiLedgerLokalResponse> listHistori(Long tellerUserId) {
    return repository
        .findByUserTransaksiIdAndTanggalTransaksiOrderByCreatedAtDesc(tellerUserId, systemDate())
        .stream()
        .map(this::toResponse)
        .toList();
  }

  @Transactional
  public TransaksiLedgerLokalMutationResponse create(
      UserAccount teller, CreateTransaksiLedgerLokalRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request Ledger Lokal wajib diisi.");
    }
    String keterangan = request.keterangan() == null ? "" : request.keterangan().trim();
    if (keterangan.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Keterangan wajib diisi.");
    }

    BigDecimal nominal = normalizeNominal(request.nominal());
    Long coaDebitId = requireLeafId(request.coaDebitId(), "COA Debet");
    Long coaCreditId = requireLeafId(request.coaCreditId(), "COA Kredit");
    String txnCode = TransaksiTxnCodes.LEDGER_LOKAL;

    if (!needsOtorisasi(teller.getId(), nominal)) {
      TransaksiLedgerLokalResponse movement =
          postPosted(
              teller.getId(), txnCode, nominal, keterangan, coaDebitId, coaCreditId, null);
      return TransaksiLedgerLokalMutationResponse.posted(
          "Transaksi Ledger Lokal berhasil dicatat.", movement);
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
              keterangan,
              coaDebitId,
              coaCreditId,
              null);
      return TransaksiLedgerLokalMutationResponse.menunggu(
          "Permintaan otorisasi Ledger Lokal berhasil dikirim.", toRequestResponse(saved));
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
            keterangan,
            coaDebitId,
            coaCreditId,
            now);
    writeSnapshot(saved, OtorisasiKeputusan.SETUJU, teller.getId(), assignee.getId(), null);

    TransaksiLedgerLokalResponse movement =
        postPosted(
            teller.getId(),
            txnCode,
            nominal,
            keterangan,
            coaDebitId,
            coaCreditId,
            saved.getId());
    return TransaksiLedgerLokalMutationResponse.posted(
        "Otorisasi langsung berhasil (Setuju). Ledger Lokal POSTED.", movement);
  }

  @Transactional
  public TransaksiLedgerLokalResponse applyOtorSetuju(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    BigDecimal nominal = normalizeNominal(decimalVal(payload, "nominal"));
    String keterangan = stringVal(payload, "keterangan");
    if (keterangan == null || keterangan.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Ledger Lokal tidak punya keterangan.");
    }
    Long coaDebitId = requireLeafId(longVal(payload, "coaDebitId"), "COA Debet");
    Long coaCreditId = requireLeafId(longVal(payload, "coaCreditId"), "COA Kredit");
    String txnCode = stringVal(payload, "txnCode");
    if (txnCode == null || txnCode.isBlank()) {
      txnCode = TransaksiTxnCodes.LEDGER_LOKAL;
    }

    return postPosted(
        req.getUserPengajuId(),
        txnCode,
        nominal,
        keterangan.trim(),
        coaDebitId,
        coaCreditId,
        req.getId());
  }

  @Transactional(readOnly = true)
  public boolean needsOtorisasi(Long tellerUserId, BigDecimal nominal) {
    UserLimitsDto lim = hakLimitService.resolveLimits(tellerUserId);
    BigDecimal limit = lim.limitLedger();
    if (limit == null) {
      return true;
    }
    return nominal.compareTo(limit) > 0;
  }

  private TransaksiLedgerLokalResponse postPosted(
      Long userTransaksiId,
      String txnCode,
      BigDecimal nominal,
      String keteranganTeller,
      Long coaDebitId,
      Long coaCreditId,
      Long otorisasiRequestId) {
    TransaksiLedgerLokal row = new TransaksiLedgerLokal();
    row.setUserTransaksiId(userTransaksiId);
    row.setTxnCode(txnCode);
    row.setNominal(nominal);
    row.setKeterangan(keteranganTeller);
    row.setTanggalTransaksi(systemDate());
    row.setStatus(TransaksiLedgerLokal.STATUS_POSTED);
    row.setCoaDebitId(coaDebitId);
    row.setCoaCreditId(coaCreditId);
    row.setOtorisasiRequestId(otorisasiRequestId);
    TransaksiLedgerLokal saved = repository.save(row);

    saved.setKodeTransaksi(
        TransaksiTxnKodeHelper.assignUnique(
            txnCode, saved.getCreatedAt(), saved.getId(), repository::existsByKodeTransaksi));
    saved = repository.save(saved);

    boolean sameCoa = coaDebitId.equals(coaCreditId);
    String ketSistem = TransaksiTxnCodes.labelOf(txnCode);
    jurnalService.postPair(
        systemDate(),
        JournalEventTypes.TRANSAKSI_LEDGER_LOKAL,
        ketSistem,
        keteranganTeller,
        coaDebitId,
        coaCreditId,
        nominal,
        JournalEventTypes.SRC_TRANSAKSI_LEDGER_LOKAL,
        saved.getId(),
        null,
        null,
        userTransaksiId,
        sameCoa);

    return toResponse(saved);
  }

  private Long requireLeafId(Long coaId, String label) {
    if (coaId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, label + " wajib dipilih.");
    }
    return coaService.requireLeafForTransaksi(coaId, label).getId();
  }

  private OtorisasiRequest createRequest(
      String status,
      String jalur,
      UserAccount pengaju,
      UserAccount assignee,
      BigDecimal nominal,
      String keterangan,
      Long coaDebitId,
      Long coaCreditId,
      Instant decidedAt) {
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.OTOR_TRANSAKSI);
    req.setStatus(status);
    req.setJalur(jalur);
    req.setLoanContractId(null);
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setSnapshotRingkas(
        buildSnapshotRingkas(
            pengaju, assignee, nominal, keterangan, coaDebitId, coaCreditId));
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
      String keterangan,
      Long coaDebitId,
      Long coaCreditId) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("jenis", HakOtorisasiCodes.OTOR_TRANSAKSI);
    map.put("limitJenis", LimitJenisCodes.LEDGER);
    map.put("txnCode", TransaksiTxnCodes.LEDGER_LOKAL);
    map.put("nominal", nominal);
    map.put("keterangan", keterangan);
    map.put("coaDebitId", coaDebitId);
    map.put("coaCreditId", coaCreditId);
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
      return "{\"limitJenis\":\"LEDGER\",\"coaDebitId\":"
          + coaDebitId
          + ",\"coaCreditId\":"
          + coaCreditId
          + "}";
    }
  }

  private Map<String, Object> parseSnapshot(String json) {
    if (json == null || json.isBlank()) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Snapshot Ledger Lokal kosong; tidak bisa Setuju.");
    }
    try {
      return objectMapper.readValue(json, new TypeReference<>() {});
    } catch (JsonProcessingException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Ledger Lokal tidak valid.");
    }
  }

  private static String stringVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    return v == null ? null : String.valueOf(v);
  }

  private static BigDecimal decimalVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Ledger Lokal tidak punya " + key + ".");
    }
    if (v instanceof BigDecimal bd) {
      return bd;
    }
    if (v instanceof Number n) {
      return BigDecimal.valueOf(n.doubleValue());
    }
    return new BigDecimal(String.valueOf(v));
  }

  private static Long longVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Ledger Lokal tidak punya " + key + ".");
    }
    if (v instanceof Number n) {
      return n.longValue();
    }
    return Long.parseLong(String.valueOf(v));
  }

  private UserAccount requireKandidatAssignee(Long assigneeUserId, BigDecimal nominal) {
    if (!kandidatService.isKandidatDenganLimit(
        assigneeUserId, HakOtorisasiCodes.OTOR_TRANSAKSI, nominal, LimitJenisCodes.LEDGER)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "User bukan kandidat otorisasi transaksi dengan limit Ledger mencukupi.");
    }
    return userAccountRepository
        .findById(assigneeUserId)
        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "User assignee tidak ditemukan."));
  }

  private void verifyAssigneePassword(UserAccount assignee, String password) {
    if (password == null || password.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Password tukang otor wajib diisi.");
    }
    if (!passwordEncoder.matches(password, assignee.getPasswordHash())) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Password tukang otor salah.");
    }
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
        r.getDecidedAt());
  }

  private TransaksiLedgerLokalResponse toResponse(TransaksiLedgerLokal r) {
    return new TransaksiLedgerLokalResponse(
        r.getId(),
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
