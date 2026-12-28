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
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.domain.TransaksiWithdrawal;
import com.motokredit.transaksi.repo.TransaksiWithdrawalRepository;
import com.motokredit.transaksi.web.dto.CreateTransaksiPenarikanRequest;
import com.motokredit.transaksi.web.dto.TransaksiPenarikanMutationResponse;
import com.motokredit.transaksi.web.dto.TransaksiRekeningLookupResponse;
import com.motokredit.transaksi.web.dto.TransaksiWithdrawalResponse;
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
 * Penarikan TUNAI/NON_TUNAI → potong saldo titipan; overlimit → OTOR_TRANSAKSI + limitJenis=PENARIKAN.
 * Model: request-only sampai Setuju (tidak ada draft withdrawal). Tanggal = tanggal sistem.
 * PHASE 13.2 — kebalikan Setoran (tag + RAK) via {@link CabangTrxJurnalService}.
 */
@Service
public class TransaksiPenarikanService {

  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final DebiturRepository debiturRepository;
  private final TransaksiWithdrawalRepository withdrawalRepository;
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

  public TransaksiPenarikanService(
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      DebiturRepository debiturRepository,
      TransaksiWithdrawalRepository withdrawalRepository,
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
    this.withdrawalRepository = withdrawalRepository;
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
  public List<CoaNodeResponse> listBankOptions(Long tellerUserId) {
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
  public List<TransaksiWithdrawalResponse> listByLoan(Long loanContractId) {
    ContractBalance balance = requireBalance(loanContractId);
    return withdrawalRepository.findByLoanContractIdOrderByCreatedAtDesc(loanContractId).stream()
        .map(w -> toResponse(w, balance.getSaldoTitipan()))
        .toList();
  }

  /**
   * Dalam limit → POSTED + saldo turun. Overlimit/limit kosong → REMOTE (MENUNGGU) atau MEJA
   * (Setuju + POSTED). Tanpa assignee saat butuh otor → 400. Saldo dicek di create dan saat Setuju.
   */
  @Transactional
  public TransaksiPenarikanMutationResponse create(
      UserAccount teller, CreateTransaksiPenarikanRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request penarikan wajib diisi.");
    }

    String metode = normalizeMetode(request.metode());
    String keterangan = request.keterangan() == null ? "" : request.keterangan().trim();
    if (keterangan.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Keterangan wajib diisi.");
    }
    if ("NON_TUNAI".equals(metode) && request.coaBankLeafId() == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "COA bank wajib dipilih untuk penarikan non tunai.");
    }
    if ("TUNAI".equals(metode) && request.coaBankLeafId() != null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Penarikan tunai tidak memakai COA bank.");
    }

    BigDecimal nominal = normalizeNominal(request.nominal());
    LoanContract loan = requireActiveByNorek(request.nomorRekeningKredit());
    // PHASE 13.2 — gate cabang home × norek sebelum mapping/otor
    cabangTrxJurnalService.assertCabangSiapUntukTag(
        cabangTrxJurnalService.resolveHomePoster(teller),
        cabangTrxJurnalService.resolveKodeCabangNorek(loan));
    requireSaldoCukup(loan.getId(), nominal);
    if (TransaksiWithdrawal.METODE_TUNAI.equals(metode)) {
      masterTransaksiService.requireSaldoKasTellerCukup(teller.getId(), nominal);
    } else if (TransaksiWithdrawal.METODE_NON_TUNAI.equals(metode)) {
      masterTransaksiService.requireSaldoGiroCukup(request.coaBankLeafId(), nominal);
    }

    masterTransaksiService.requireCompleteForPenarikan(teller.getId(), metode);
    long[] pair =
        masterTransaksiService.resolvePenarikanPostingPair(
            teller.getId(), metode, request.coaBankLeafId());
    Long coaDebitId = pair[0];
    Long coaCreditId = pair[1];

    if (!needsOtorisasi(teller.getId(), nominal)) {
      TransaksiWithdrawalResponse withdrawal =
          postPosted(
              teller.getId(),
              loan,
              nominal,
              metode,
              keterangan,
              coaDebitId,
              coaCreditId,
              null);
      return TransaksiPenarikanMutationResponse.posted(
          "Penarikan berhasil. Saldo titipan diperbarui.",
          withdrawal,
          resolvePrintValidasi(withdrawal));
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
              loan,
              teller,
              assignee,
              nominal,
              metode,
              keterangan,
              request.coaBankLeafId(),
              null);
      return TransaksiPenarikanMutationResponse.menunggu(
          "Permintaan otorisasi penarikan berhasil dikirim. Saldo belum turun.",
          toRequestResponse(saved));
    }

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

    TransaksiWithdrawalResponse withdrawal =
        postPosted(
            teller.getId(),
            loan,
            nominal,
            metode,
            keterangan,
            coaDebitId,
            coaCreditId,
            saved.getId());
    return TransaksiPenarikanMutationResponse.posted(
        "Otorisasi langsung berhasil (Setuju). Penarikan POSTED; saldo titipan diperbarui.",
        withdrawal,
        resolvePrintValidasi(withdrawal));
  }

  /**
   * Inbox Setuju OTOR_TRANSAKSI (limitJenis=PENARIKAN) — replay payload → POSTED + saldo turun.
   * Withdrawal dibuat atas nama pengaju (user_transaksi = pengaju). Cek saldo ulang saat Setuju.
   */
  @Transactional
  public TransaksiWithdrawalResponse applyOtorSetuju(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    String norek = stringVal(payload, "nomorRekeningKredit");
    BigDecimal nominal = decimalVal(payload, "nominal");
    String metode = normalizeMetode(stringVal(payload, "metode"));
    String keterangan = stringVal(payload, "keterangan");
    if (keterangan == null || keterangan.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot penarikan tidak punya keterangan.");
    }

    Long pengajuId = req.getUserPengajuId();
    LoanContract loan = requireActiveByNorek(norek);
    BigDecimal nom = normalizeNominal(nominal);
    requireSaldoCukup(loan.getId(), nom);
    Long coaBankLeafId = longVal(payload, "coaBankLeafId");
    if (TransaksiWithdrawal.METODE_TUNAI.equals(metode)) {
      masterTransaksiService.requireSaldoKasTellerCukup(pengajuId, nom);
    } else if (TransaksiWithdrawal.METODE_NON_TUNAI.equals(metode)) {
      masterTransaksiService.requireSaldoGiroCukup(coaBankLeafId, nom);
    }

    masterTransaksiService.requireCompleteForPenarikan(pengajuId, metode);
    long[] pair =
        masterTransaksiService.resolvePenarikanPostingPair(pengajuId, metode, coaBankLeafId);

    return postPosted(
        pengajuId,
        loan,
        nom,
        metode,
        keterangan.trim(),
        pair[0],
        pair[1],
        req.getId());
  }

  /** Dry-run jurnal penarikan dari snapshot otor — tanpa cek saldo / POST / GL. */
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
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot penarikan tidak punya keterangan.");
    }
    Long pengajuId = req.getUserPengajuId();
    LoanContract loan = requireActiveByNorek(norek);
    Long coaBankLeafId = longVal(payload, "coaBankLeafId");
    masterTransaksiService.requireCompleteForPenarikan(pengajuId, metode);
    long[] pair =
        masterTransaksiService.resolvePenarikanPostingPair(pengajuId, metode, coaBankLeafId);
    String txnCode = txnCodeOfPenarikan(metode);
    UserAccount pengaju =
        userAccountRepository
            .findById(pengajuId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.CONFLICT, "Pengaju penarikan tidak ditemukan."));
    String home = cabangTrxJurnalService.resolveHomePoster(pengaju);
    String norekCabang = cabangTrxJurnalService.resolveKodeCabangNorek(loan);
    // pair penarikan: [titipan, kas/bank]
    return new ArrayList<>(
        jurnalPreviewHelper.fromMulti(
            cabangTrxJurnalService.buildPenarikanLines(
                home,
                norekCabang,
                pair[1],
                pair[0],
                normalizeNominal(nominal),
                keteranganSistem(txnCode, loan),
                keterangan.trim()),
            JournalEventTypes.TRANSAKSI_WITHDRAWAL,
            "PENARIKAN"));
  }

  /** Limit kosong/NULL ATAU nominal > limit → wajib otor. */
  @Transactional(readOnly = true)
  public boolean needsOtorisasi(Long tellerUserId, BigDecimal nominal) {
    UserLimitsDto lim = hakLimitService.resolveLimits(tellerUserId);
    BigDecimal limit = lim.limitPenarikan();
    if (limit == null) {
      return true;
    }
    return nominal.compareTo(limit) > 0;
  }

  private TransaksiWithdrawalResponse postPosted(
      Long userTransaksiId,
      LoanContract loan,
      BigDecimal nominal,
      String metode,
      String keterangan,
      Long coaDebitId,
      Long coaCreditId,
      Long otorisasiRequestId) {
    ContractBalance balance = requireBalance(loan.getId());
    requireSaldoCukup(balance, nominal);
    balance.setSaldoTitipan(balance.getSaldoTitipan().subtract(nominal));
    balance.touchUpdatedAt();
    balanceRepository.save(balance);

    TransaksiWithdrawal withdrawal = new TransaksiWithdrawal();
    withdrawal.setLoanContractId(loan.getId());
    withdrawal.setUserTransaksiId(userTransaksiId);
    withdrawal.setNomorRekeningKredit(loan.getNomorRekeningKredit());
    withdrawal.setNominal(nominal);
    withdrawal.setMetode(metode);
    withdrawal.setKeterangan(keterangan);
    withdrawal.setTanggalTarik(systemDate());
    withdrawal.setStatus(TransaksiWithdrawal.STATUS_POSTED);
    withdrawal.setCoaDebitId(coaDebitId);
    withdrawal.setCoaCreditId(coaCreditId);
    withdrawal.setOtorisasiRequestId(otorisasiRequestId);
    TransaksiWithdrawal saved = withdrawalRepository.save(withdrawal);

    String txnCode = txnCodeOfPenarikan(metode);
    saved.setTxnCode(txnCode);
    saved.setKodeTransaksi(
        TransaksiTxnKodeHelper.assignUnique(
            txnCode, saved.getCreatedAt(), saved.getId(), withdrawalRepository::existsByKodeTransaksi));
    saved = withdrawalRepository.save(saved);

    UserAccount poster =
        userAccountRepository
            .findById(userTransaksiId)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.CONFLICT, "User transaksi penarikan tidak ditemukan."));
    String home = cabangTrxJurnalService.resolveHomePoster(poster);
    String norekCabang = cabangTrxJurnalService.resolveKodeCabangNorek(loan);
    // coaDebitId=titipan, coaCreditId=kas/bank — service cabang pakai (kas, titipan)
    cabangTrxJurnalService.postPenarikan(
        systemDate(),
        JournalEventTypes.TRANSAKSI_WITHDRAWAL,
        keteranganSistem(txnCode, loan),
        keterangan,
        home,
        norekCabang,
        coaCreditId,
        coaDebitId,
        nominal,
        JournalEventTypes.SRC_TRANSAKSI_WITHDRAWAL,
        saved.getId(),
        loan.getId(),
        userTransaksiId,
        authorizedByResolver.resolveAuthorizedByUserId(otorisasiRequestId));

    return toResponse(saved, balance.getSaldoTitipan());
  }

  private static String txnCodeOfPenarikan(String metode) {
    if (TransaksiWithdrawal.METODE_TUNAI.equals(metode)) {
      return TransaksiTxnCodes.PENARIKAN_TUNAI;
    }
    return TransaksiTxnCodes.PENARIKAN_NON_TUNAI;
  }

  private String keteranganSistem(String txnCode, LoanContract loan) {
    return TransaksiTxnCodes.labelOf(txnCode) + " " + jurnalKeteranganHelper.kreditAnDebitur(loan);
  }

  private void requireSaldoCukup(Long loanContractId, BigDecimal nominal) {
    requireSaldoCukup(requireBalance(loanContractId), nominal);
  }

  private void requireSaldoCukup(ContractBalance balance, BigDecimal nominal) {
    if (balance.getSaldoTitipan().compareTo(nominal) < 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Saldo titipan tidak mencukupi. Saldo: "
              + balance.getSaldoTitipan().toPlainString()
              + ", nominal: "
              + nominal.toPlainString()
              + ".");
    }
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
    map.put("limitJenis", LimitJenisCodes.PENARIKAN);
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
      return "{\"loanContractId\":" + loan.getId() + ",\"limitJenis\":\"PENARIKAN\"}";
    }
  }

  private Map<String, Object> parseSnapshot(String json) {
    if (json == null || json.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot penarikan kosong; tidak bisa Setuju.");
    }
    try {
      return objectMapper.readValue(json, new TypeReference<>() {});
    } catch (JsonProcessingException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot penarikan tidak valid.");
    }
  }

  private static String stringVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    return v == null ? null : String.valueOf(v);
  }

  private static BigDecimal decimalVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot penarikan tidak punya " + key + ".");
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
        assigneeUserId, HakOtorisasiCodes.OTOR_TRANSAKSI, nominal, LimitJenisCodes.PENARIKAN)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "User bukan kandidat otorisasi transaksi dengan limit penarikan mencukupi.");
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

    com.motokredit.loan.policy.LoanTitipanPolicy.assertTitipanKeluarDiizinkan(loan);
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
   * Header cetak bersifat opsional: gagal menyusun header tidak membatalkan penarikan yang sudah
   * POSTED.
   */
  private PrintValidasiHeader resolvePrintValidasi(TransaksiWithdrawalResponse withdrawal) {
    if (withdrawal == null || withdrawal.id() == null) {
      return null;
    }
    try {
      return printValidasiService.resolvePenarikanPosted(withdrawal.id());
    } catch (RuntimeException ex) {
      return null;
    }
  }

  private TransaksiWithdrawalResponse toResponse(TransaksiWithdrawal w, BigDecimal saldoTitipan) {
    return new TransaksiWithdrawalResponse(
        w.getId(),
        w.getLoanContractId(),
        w.getNomorRekeningKredit(),
        w.getNominal(),
        w.getMetode(),
        w.getKeterangan(),
        w.getTanggalTarik(),
        w.getStatus(),
        w.getCoaDebitId(),
        w.getCoaCreditId(),
        saldoTitipan,
        w.getTxnCode(),
        w.getKodeTransaksi(),
        w.getCreatedAt());
  }
}
