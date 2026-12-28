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
import com.motokredit.accounting.service.JurnalKeteranganHelper;
import com.motokredit.accounting.service.JurnalPreviewHelper;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.master.transaksi.domain.MasterTransaksiMappingCodes;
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
import com.motokredit.printvalidasi.PrintValidasiHeader;
import com.motokredit.printvalidasi.PrintValidasiService;
import com.motokredit.transaksi.domain.TransaksiDeposit;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.repo.TransaksiDepositRepository;
import com.motokredit.transaksi.web.dto.CreateTransaksiSetoranRequest;
import com.motokredit.transaksi.web.dto.TransaksiDepositResponse;
import com.motokredit.transaksi.web.dto.TransaksiRekeningLookupResponse;
import com.motokredit.transaksi.web.dto.TransaksiSetoranMutationResponse;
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
 * Section 4A.1 + 4A.2 — Setoran TUNAI/TRANSFER → saldo titipan; overlimit → OTOR_TRANSAKSI.
 * Model: request-only sampai Setuju (tidak ada draft deposit). Tanggal = tanggal sistem (4B.1).
 * Phase 6.3.1 — jurnal AUTO {@code TRANSAKSI_DEPOSIT} saat POSTED.
 * PHASE 13.1 — tag {@code kode_cabang} + RAK lintas via {@link CabangTrxJurnalService}.
 */
@Service
public class TransaksiSetoranService {

  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final DebiturRepository debiturRepository;
  private final TransaksiDepositRepository depositRepository;
  private final MasterTransaksiService masterTransaksiService;
  private final HakLimitService hakLimitService;
  private final OtorisasiKandidatService kandidatService;
  private final OtorisasiRequestRepository requestRepository;
  private final OtorisasiSnapshotRepository snapshotRepository;
  private final UserAccountRepository userAccountRepository;
  private final PasswordAuthGuard passwordAuthGuard;
  private final ObjectMapper objectMapper;
  private final SystemDateService systemDateService;
  private final CabangTrxJurnalService cabangTrxJurnalService;
  private final JurnalPreviewHelper jurnalPreviewHelper;
  private final JurnalKeteranganHelper jurnalKeteranganHelper;
  private final OtorisasiAuthorizedByResolver authorizedByResolver;
  private final PrintValidasiService printValidasiService;

  public TransaksiSetoranService(
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      DebiturRepository debiturRepository,
      TransaksiDepositRepository depositRepository,
      MasterTransaksiService masterTransaksiService,
      HakLimitService hakLimitService,
      OtorisasiKandidatService kandidatService,
      OtorisasiRequestRepository requestRepository,
      OtorisasiSnapshotRepository snapshotRepository,
      UserAccountRepository userAccountRepository,
      PasswordAuthGuard passwordAuthGuard,
      ObjectMapper objectMapper,
      SystemDateService systemDateService,
      CabangTrxJurnalService cabangTrxJurnalService,
      JurnalPreviewHelper jurnalPreviewHelper,
      JurnalKeteranganHelper jurnalKeteranganHelper,
      OtorisasiAuthorizedByResolver authorizedByResolver,
      PrintValidasiService printValidasiService) {
    this.loanContractRepository = loanContractRepository;
    this.balanceRepository = balanceRepository;
    this.debiturRepository = debiturRepository;
    this.depositRepository = depositRepository;
    this.masterTransaksiService = masterTransaksiService;
    this.hakLimitService = hakLimitService;
    this.kandidatService = kandidatService;
    this.requestRepository = requestRepository;
    this.snapshotRepository = snapshotRepository;
    this.userAccountRepository = userAccountRepository;
    this.passwordAuthGuard = passwordAuthGuard;
    this.objectMapper = objectMapper;
    this.systemDateService = systemDateService;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
    this.jurnalPreviewHelper = jurnalPreviewHelper;
    this.jurnalKeteranganHelper = jurnalKeteranganHelper;
    this.authorizedByResolver = authorizedByResolver;
    this.printValidasiService = printValidasiService;
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listBankTransferOptions(Long tellerUserId) {
    return masterTransaksiService.listUnionBankLeaves();
  }

  @Transactional(readOnly = true)
  public TransaksiRekeningLookupResponse lookupByNorek(String norek) {
    LoanContract loan = requireActiveByNorek(norek);
    ContractBalance balance = requireBalance(loan.getId());
    Debitur d = debiturRepository.findById(loan.getDebtorId()).orElse(null);
    return new TransaksiRekeningLookupResponse(
        loan.getId(),
        loan.getNomorRekeningKredit(),
        loan.getNomorKontrak(),
        loan.getNoReferensiInternal(),
        loan.getStatus(),
        loan.getDebtorId(),
        d == null ? null : d.getCif(),
        d == null ? null : d.getNamaLengkap(),
        balance.getSaldoTitipan(),
        systemDate());
  }

  @Transactional(readOnly = true)
  public List<TransaksiDepositResponse> listByLoan(Long loanContractId) {
    ContractBalance balance = requireBalance(loanContractId);
    return depositRepository.findByLoanContractIdOrderByCreatedAtDesc(loanContractId).stream()
        .map(d -> toResponse(d, balance.getSaldoTitipan()))
        .toList();
  }

  /**
   * Dalam limit → POSTED + saldo naik. Overlimit/limit kosong → REMOTE (MENUNGGU) atau MEJA
   * (Setuju + POSTED). Tanpa assignee saat butuh otor → 400.
   */
  @Transactional
  public TransaksiSetoranMutationResponse create(UserAccount teller, CreateTransaksiSetoranRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request setoran wajib diisi.");
    }

    String metode = normalizeMetode(request.metode());
    String keterangan = request.keterangan() == null ? "" : request.keterangan().trim();
    if (keterangan.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Keterangan wajib diisi.");
    }
    if ("NON_TUNAI".equals(metode) && request.coaBankLeafId() == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "COA bank wajib dipilih untuk setoran non tunai.");
    }
    if ("TUNAI".equals(metode) && request.coaBankLeafId() != null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Setoran tunai tidak memakai COA bank.");
    }

    BigDecimal nominal = normalizeNominal(request.nominal());
    LoanContract loan = requireActiveByNorek(request.nomorRekeningKredit());
    // PHASE 13.1 — gate cabang home × norek sebelum mapping/otor
    cabangTrxJurnalService.assertCabangSiapUntukTag(
        cabangTrxJurnalService.resolveHomePoster(teller),
        cabangTrxJurnalService.resolveKodeCabangNorek(loan));

    // Gate COA dulu (4A.1.2) — juga untuk jalur otor (mapping harus siap sebelum Setuju)
    masterTransaksiService.requireCompleteForSetoran(teller.getId(), metode);
    long[] pair =
        masterTransaksiService.resolveSetoranPostingPair(
            teller.getId(), metode, request.coaBankLeafId());
    Long coaDebitId = pair[0];
    Long coaCreditId = pair[1];

    if (!needsOtorisasi(teller.getId(), nominal)) {
      TransaksiDepositResponse deposit =
          postPosted(
              teller.getId(),
              loan,
              nominal,
              metode,
              keterangan,
              coaDebitId,
              coaCreditId,
              null);
      return TransaksiSetoranMutationResponse.posted(
          "Setoran berhasil. Saldo titipan diperbarui.", deposit, resolvePrintValidasi(deposit));
    }

    // Overlimit / limit kosong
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
              loan,
              teller,
              assignee,
              nominal,
              metode,
              keterangan,
              request.coaBankLeafId(),
              null);
      return TransaksiSetoranMutationResponse.menunggu(
          "Permintaan otorisasi setoran berhasil dikirim. Saldo belum naik.",
          toRequestResponse(saved));
    }

    // MEJA — password + Setuju langsung → POSTED
    verifyAssigneePassword(assignee, request.password());
    Instant now = Instant.now();
    OtorisasiRequest saved =
        createRequest(
            OtorisasiRequestStatus.DISETUJUI,
            OtorisasiJalur.MEJA,
            loan,
            teller,
            assignee,
            nominal,
            metode,
            keterangan,
            request.coaBankLeafId(),
            now);
    writeSnapshot(
        saved, OtorisasiKeputusan.SETUJU, teller.getId(), assignee.getId(), null);

    TransaksiDepositResponse deposit =
        postPosted(
            teller.getId(),
            loan,
            nominal,
            metode,
            keterangan,
            coaDebitId,
            coaCreditId,
            saved.getId());
    return TransaksiSetoranMutationResponse.posted(
        "Otorisasi langsung berhasil (Setuju). Setoran POSTED; saldo titipan diperbarui.",
        deposit,
        resolvePrintValidasi(deposit));
  }

  /**
   * Inbox Setuju OTOR_TRANSAKSI — replay payload dari snapshot_ringkas → POSTED + saldo naik.
   * Deposit dibuat atas nama pengaju (user_transaksi = pengaju).
   */
  @Transactional
  public TransaksiDepositResponse applyOtorSetuju(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    String norek = stringVal(payload, "nomorRekeningKredit");
    BigDecimal nominal = decimalVal(payload, "nominal");
    String metode = normalizeMetode(stringVal(payload, "metode"));
    String keterangan = stringVal(payload, "keterangan");
    if (keterangan == null || keterangan.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot setoran tidak punya keterangan.");
    }

    Long pengajuId = req.getUserPengajuId();
    LoanContract loan = requireActiveByNorek(norek);
    masterTransaksiService.requireCompleteForSetoran(pengajuId, metode);
    Long coaBankLeafId = longVal(payload, "coaBankLeafId");
    long[] pair =
        masterTransaksiService.resolveSetoranPostingPair(pengajuId, metode, coaBankLeafId);

    return postPosted(
        pengajuId,
        loan,
        normalizeNominal(nominal),
        metode,
        keterangan.trim(),
        pair[0],
        pair[1],
        req.getId());
  }

  /** Dry-run jurnal setoran dari snapshot otor — tanpa POST/saldo/GL. */
  @Transactional(readOnly = true)
  public List<JurnalPreviewHelper.PreviewLine> previewJurnalFromOtor(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    String norek = stringVal(payload, "nomorRekeningKredit");
    BigDecimal nominal = decimalVal(payload, "nominal");
    String metode = normalizeMetode(stringVal(payload, "metode"));
    String keterangan = stringVal(payload, "keterangan");
    if (keterangan == null || keterangan.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot setoran tidak punya keterangan.");
    }
    Long pengajuId = req.getUserPengajuId();
    LoanContract loan = requireActiveByNorek(norek);
    masterTransaksiService.requireCompleteForSetoran(pengajuId, metode);
    Long coaBankLeafId = longVal(payload, "coaBankLeafId");
    long[] pair =
        masterTransaksiService.resolveSetoranPostingPair(pengajuId, metode, coaBankLeafId);
    String txnCode = txnCodeOfSetoran(metode);
    UserAccount pengaju =
        userAccountRepository
            .findById(pengajuId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.CONFLICT, "Pengaju setoran tidak ditemukan."));
    String home = cabangTrxJurnalService.resolveHomePoster(pengaju);
    String norekCabang = cabangTrxJurnalService.resolveKodeCabangNorek(loan);
    return new ArrayList<>(
        jurnalPreviewHelper.fromMulti(
            cabangTrxJurnalService.buildSetoranLines(
                home,
                norekCabang,
                pair[0],
                pair[1],
                normalizeNominal(nominal),
                keteranganSistem(txnCode, loan),
                keterangan.trim()),
            JournalEventTypes.TRANSAKSI_DEPOSIT,
            "SETORAN"));
  }

  /** Limit kosong/NULL ATAU nominal > limit → wajib otor. */
  @Transactional(readOnly = true)
  public boolean needsOtorisasi(Long tellerUserId, BigDecimal nominal) {
    UserLimitsDto lim = hakLimitService.resolveLimits(tellerUserId);
    BigDecimal limit = lim.limitSetoran();
    if (limit == null) {
      return true;
    }
    return nominal.compareTo(limit) > 0;
  }

  private TransaksiDepositResponse postPosted(
      Long userTransaksiId,
      LoanContract loan,
      BigDecimal nominal,
      String metode,
      String keterangan,
      Long coaDebitId,
      Long coaCreditId,
      Long otorisasiRequestId) {
    ContractBalance balance = requireBalance(loan.getId());
    balance.setSaldoTitipan(balance.getSaldoTitipan().add(nominal));
    balance.touchUpdatedAt();
    balanceRepository.save(balance);

    TransaksiDeposit deposit = new TransaksiDeposit();
    deposit.setLoanContractId(loan.getId());
    deposit.setUserTransaksiId(userTransaksiId);
    deposit.setNomorRekeningKredit(loan.getNomorRekeningKredit());
    deposit.setNominal(nominal);
    deposit.setMetode(metode);
    deposit.setKeterangan(keterangan);
    deposit.setTanggalSetor(systemDate());
    deposit.setStatus(TransaksiDeposit.STATUS_POSTED);
    deposit.setCoaDebitId(coaDebitId);
    deposit.setCoaCreditId(coaCreditId);
    deposit.setOtorisasiRequestId(otorisasiRequestId);
    TransaksiDeposit saved = depositRepository.save(deposit);

    String txnCode = txnCodeOfSetoran(metode);
    saved.setTxnCode(txnCode);
    saved.setKodeTransaksi(
        TransaksiTxnKodeHelper.assignUnique(
            txnCode, saved.getCreatedAt(), saved.getId(), depositRepository::existsByKodeTransaksi));
    saved = depositRepository.save(saved);

    UserAccount poster =
        userAccountRepository
            .findById(userTransaksiId)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.CONFLICT, "User transaksi setoran tidak ditemukan."));
    String home = cabangTrxJurnalService.resolveHomePoster(poster);
    String norekCabang = cabangTrxJurnalService.resolveKodeCabangNorek(loan);
    cabangTrxJurnalService.postSetoran(
        systemDate(),
        JournalEventTypes.TRANSAKSI_DEPOSIT,
        keteranganSistem(txnCode, loan),
        keterangan,
        home,
        norekCabang,
        coaDebitId,
        coaCreditId,
        nominal,
        JournalEventTypes.SRC_TRANSAKSI_DEPOSIT,
        saved.getId(),
        loan.getId(),
        userTransaksiId,
        authorizedByResolver.resolveAuthorizedByUserId(otorisasiRequestId));

    return toResponse(saved, balance.getSaldoTitipan());
  }

  private static String txnCodeOfSetoran(String metode) {
    if (TransaksiDeposit.METODE_TUNAI.equals(metode)) {
      return TransaksiTxnCodes.SETORAN_TUNAI;
    }
    return TransaksiTxnCodes.SETORAN_NON_TUNAI;
  }

  private String keteranganSistem(String txnCode, LoanContract loan) {
    return TransaksiTxnCodes.labelOf(txnCode) + " " + jurnalKeteranganHelper.kreditAnDebitur(loan);
  }

  private OtorisasiRequest createRequest(
      String status,
      String jalur,
      LoanContract loan,
      UserAccount pengaju,
      UserAccount assignee,
      BigDecimal nominal,
      String metode,
      String keterangan,
      Long coaBankLeafId,
      Instant decidedAt) {
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.OTOR_TRANSAKSI);
    req.setStatus(status);
    req.setJalur(jalur);
    req.setLoanContractId(loan.getId());
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setSnapshotRingkas(
        buildSnapshotRingkas(
            loan, pengaju, assignee, nominal, metode, keterangan, coaBankLeafId));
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
      LoanContract loan,
      UserAccount pengaju,
      UserAccount assignee,
      BigDecimal nominal,
      String metode,
      String keterangan,
      Long coaBankLeafId) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("jenis", HakOtorisasiCodes.OTOR_TRANSAKSI);
    map.put("limitJenis", LimitJenisCodes.SETORAN);
    map.put("loanContractId", loan.getId());
    map.put("nomorRekeningKredit", loan.getNomorRekeningKredit());
    map.put("noReferensiInternal", loan.getNoReferensiInternal());
    map.put("nomorKontrak", loan.getNomorKontrak());
    map.put("nominal", nominal);
    map.put("metode", metode);
    map.put("keterangan", keterangan);
    map.put("tanggalSistem", systemDate().toString());
    if (coaBankLeafId != null) {
      map.put("coaBankLeafId", coaBankLeafId);
    }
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
      return "{\"loanContractId\":" + loan.getId() + ",\"limitJenis\":\"SETORAN\"}";
    }
  }

  private Map<String, Object> parseSnapshot(String json) {
    if (json == null || json.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot setoran kosong; tidak bisa Setuju.");
    }
    try {
      return objectMapper.readValue(json, new TypeReference<>() {});
    } catch (JsonProcessingException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot setoran tidak valid.");
    }
  }

  private static String stringVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    return v == null ? null : String.valueOf(v);
  }

  private static BigDecimal decimalVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot setoran tidak punya " + key + ".");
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
      return null;
    }
    if (v instanceof Number n) {
      return n.longValue();
    }
    return Long.parseLong(String.valueOf(v));
  }

  private UserAccount requireKandidatAssignee(Long assigneeUserId, BigDecimal nominal) {
    if (!kandidatService.isKandidatDenganLimit(
        assigneeUserId, HakOtorisasiCodes.OTOR_TRANSAKSI, nominal, LimitJenisCodes.SETORAN)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "User bukan kandidat otorisasi transaksi dengan limit setoran mencukupi.");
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

  private LoanContract requireActiveByNorek(String norekRaw) {
    if (norekRaw == null || norekRaw.isBlank()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nomor rekening kredit tidak ditemukan atau belum aktif.");
    }
    String norek = norekRaw.trim();
    LoanContract loan =
        loanContractRepository
            .findByNomorRekeningKredit(norek)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Nomor rekening kredit tidak ditemukan atau belum aktif."));

    com.motokredit.loan.policy.LoanTitipanPolicy.assertUangMasukTitipanDiizinkan(loan);
    if (!LoanContractStatus.ACTIVE.equals(loan.getStatus())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nomor rekening kredit tidak ditemukan atau belum aktif.");
    }
    if (loan.getNomorRekeningKredit() == null || loan.getNomorRekeningKredit().isBlank()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nomor rekening kredit tidak ditemukan atau belum aktif.");
    }
    return loan;
  }

  private ContractBalance requireBalance(Long loanContractId) {
    return balanceRepository
        .findById(loanContractId)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.CONFLICT,
                    "Saldo titipan belum tersedia untuk kredit ini (belum aktif?)."));
  }

  private BigDecimal normalizeNominal(BigDecimal nominal) {
    if (nominal == null || nominal.compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nominal harus lebih dari 0.");
    }
    return nominal.setScale(2, RoundingMode.HALF_UP);
  }

  private String normalizeMetode(String metode) {
    try {
      return MasterTransaksiMappingCodes.normalizeChannelMetode(metode);
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ex.getMessage());
    }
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

  /**
   * Header cetak bersifat opsional: gagal menyusun header tidak membatalkan setoran yang sudah
   * POSTED.
   */
  private PrintValidasiHeader resolvePrintValidasi(TransaksiDepositResponse deposit) {
    if (deposit == null || deposit.id() == null) {
      return null;
    }
    try {
      return printValidasiService.resolveSetoranPosted(deposit.id());
    } catch (RuntimeException ex) {
      return null;
    }
  }

  private TransaksiDepositResponse toResponse(TransaksiDeposit d, BigDecimal saldoTitipan) {
    return new TransaksiDepositResponse(
        d.getId(),
        d.getLoanContractId(),
        d.getNomorRekeningKredit(),
        d.getNominal(),
        d.getMetode(),
        d.getKeterangan(),
        d.getTanggalSetor(),
        d.getStatus(),
        d.getCoaDebitId(),
        d.getCoaCreditId(),
        saldoTitipan,
        d.getTxnCode(),
        d.getKodeTransaksi(),
        d.getCreatedAt());
  }
}
