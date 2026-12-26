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
import com.motokredit.transaksi.domain.TransaksiIncome;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.repo.TransaksiIncomeRepository;
import com.motokredit.transaksi.web.dto.CreateTransaksiPendapatanRequest;
import com.motokredit.transaksi.web.dto.TransaksiIncomeResponse;
import com.motokredit.transaksi.web.dto.TransaksiPendapatanMutationResponse;
import com.motokredit.transaksi.web.dto.TransaksiRekeningLookupResponse;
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
 * Pendapatan: sumber TITIPAN / TUNAI / NON_TUNAI + penempatan leaf bebas (dengan exclude).
 * Overlimit → OTOR_TRANSAKSI + limitJenis=PENDAPATAN.
 * PHASE 13.4 — tag {@code kode_cabang} + RAK lintas via {@link CabangTrxJurnalService}.
 */
@Service
public class TransaksiPendapatanService {

  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final DebiturRepository debiturRepository;
  private final TransaksiIncomeRepository incomeRepository;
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

  public TransaksiPendapatanService(
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      DebiturRepository debiturRepository,
      TransaksiIncomeRepository incomeRepository,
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
    this.incomeRepository = incomeRepository;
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
  public List<CoaNodeResponse> listPenempatanOptions(
      Long tellerUserId, String nomorRekeningKredit, Long coaBankLeafId) {
    String channel;
    try {
      channel =
          MasterTransaksiService.inferPendapatanChannel(nomorRekeningKredit, coaBankLeafId);
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ex.getMessage());
    }
    masterTransaksiService.requireCompleteForPendapatan(tellerUserId, channel);
    Long sumberId =
        masterTransaksiService.resolvePendapatanSumberCoaId(
            tellerUserId, channel, coaBankLeafId);
    return masterTransaksiService.listPendapatanPenempatanOptions(tellerUserId, sumberId);
  }

  @Transactional(readOnly = true)
  public TransaksiRekeningLookupResponse lookupByNorek(String norek) {
    LoanContract loan = requireByNorekForTitipanKeluar(norek);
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
  public List<TransaksiIncomeResponse> listHistori(Long tellerUserId, Long loanContractId) {
    List<TransaksiIncome> rows;
    if (loanContractId != null) {
      rows = incomeRepository.findByLoanContractIdOrderByCreatedAtDesc(loanContractId);
    } else {
      rows =
          incomeRepository.findByUserTransaksiIdAndTanggalTransaksiOrderByCreatedAtDesc(
              tellerUserId, systemDate());
    }
    return rows.stream().map(this::toResponseFresh).toList();
  }

  @Transactional
  public TransaksiPendapatanMutationResponse create(
      UserAccount teller, CreateTransaksiPendapatanRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request pendapatan wajib diisi.");
    }

    String keterangan = request.keterangan() == null ? "" : request.keterangan().trim();
    if (keterangan.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Keterangan wajib diisi.");
    }

    String channel;
    try {
      channel =
          MasterTransaksiService.inferPendapatanChannel(
              request.nomorRekeningKredit(), request.coaBankLeafId());
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    BigDecimal nominal = normalizeNominal(request.nominal());
    LoanContract loan = null;
    if (TransaksiIncome.CHANNEL_TITIPAN.equals(channel)) {
      loan = requireByNorekForTitipanKeluar(request.nomorRekeningKredit());
      requireSaldoCukup(loan.getId(), nominal);
    }

    String uangCabang = resolveUangCabang(teller, loan, channel);
    String pendCabang = resolvePendCabang(teller, request.kodeCabang());
    cabangTrxJurnalService.assertCabangSiapUntukTag(uangCabang, pendCabang);

    masterTransaksiService.requireCompleteForPendapatan(teller.getId(), channel);
    Long coaDebitId =
        masterTransaksiService.resolvePendapatanSumberCoaId(
            teller.getId(), channel, request.coaBankLeafId());
    Long coaCreditId =
        masterTransaksiService.requirePendapatanPenempatanCoaId(
            teller.getId(), coaDebitId, request.coaPenempatanId());
    // Sumber dana (Debet) tidak boleh negatif; penempatan (Kredit) bebas.
    if (!TransaksiIncome.CHANNEL_TITIPAN.equals(channel)) {
      masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
          teller.getId(), coaDebitId, nominal, BigDecimal.ZERO);
    }

    if (!needsOtorisasi(teller.getId(), nominal)) {
      TransaksiIncomeResponse income =
          postPosted(
              teller.getId(),
              loan,
              nominal,
              channel,
              keterangan,
              coaDebitId,
              coaCreditId,
              pendCabang,
              null);
      return TransaksiPendapatanMutationResponse.posted(
          "Pendapatan berhasil dicatat.", income, resolvePrintValidasi(income));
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
              channel,
              keterangan,
              request.coaBankLeafId(),
              request.coaPenempatanId(),
              pendCabang,
              null);
      return TransaksiPendapatanMutationResponse.menunggu(
          "Permintaan otorisasi pendapatan berhasil dikirim.", toRequestResponse(saved));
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
            channel,
            keterangan,
            request.coaBankLeafId(),
            request.coaPenempatanId(),
            pendCabang,
            now);
    writeSnapshot(saved, OtorisasiKeputusan.SETUJU, teller.getId(), assignee.getId(), null);

    TransaksiIncomeResponse income =
        postPosted(
            teller.getId(),
            loan,
            nominal,
            channel,
            keterangan,
            coaDebitId,
            coaCreditId,
            pendCabang,
            saved.getId());
    return TransaksiPendapatanMutationResponse.posted(
        "Otorisasi langsung berhasil (Setuju). Pendapatan POSTED.",
        income,
        resolvePrintValidasi(income));
  }

  @Transactional
  public TransaksiIncomeResponse applyOtorSetuju(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    String channel = normalizeChannel(stringVal(payload, "channel"));
    BigDecimal nominal = normalizeNominal(decimalVal(payload, "nominal"));
    String keterangan = stringVal(payload, "keterangan");
    if (keterangan == null || keterangan.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot pendapatan tidak punya keterangan.");
    }
    Long coaBankLeafId = longVal(payload, "coaBankLeafId");
    Long coaPenempatanId = longVal(payload, "coaPenempatanId");
    if (coaPenempatanId == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot pendapatan tidak punya COA penempatan.");
    }
    String pendCabang = stringVal(payload, "kodeCabang");

    Long pengajuId = req.getUserPengajuId();
    UserAccount pengaju =
        userAccountRepository
            .findById(pengajuId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.CONFLICT, "Pengaju pendapatan tidak ditemukan."));
    LoanContract loan = null;
    if (TransaksiIncome.CHANNEL_TITIPAN.equals(channel)) {
      loan = requireByNorekForTitipanKeluar(stringVal(payload, "nomorRekeningKredit"));
      requireSaldoCukup(loan.getId(), nominal);
    }

    String uangCabang = resolveUangCabang(pengaju, loan, channel);
    if (pendCabang == null || pendCabang.isBlank()) {
      pendCabang = resolvePendCabang(pengaju, null);
    }
    cabangTrxJurnalService.assertCabangSiapUntukTag(uangCabang, pendCabang);

    masterTransaksiService.requireCompleteForPendapatan(pengajuId, channel);
    Long coaDebitId =
        masterTransaksiService.resolvePendapatanSumberCoaId(pengajuId, channel, coaBankLeafId);
    Long coaCreditId =
        masterTransaksiService.requirePendapatanPenempatanCoaId(
            pengajuId, coaDebitId, coaPenempatanId);
    if (!TransaksiIncome.CHANNEL_TITIPAN.equals(channel)) {
      masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
          pengajuId, coaDebitId, nominal, BigDecimal.ZERO);
    }

    return postPosted(
        pengajuId,
        loan,
        nominal,
        channel,
        keterangan.trim(),
        coaDebitId,
        coaCreditId,
        pendCabang,
        req.getId());
  }

  /** Dry-run jurnal pendapatan dari snapshot otor — tanpa POST/saldo/GL. */
  @Transactional(readOnly = true)
  public List<JurnalPreviewHelper.PreviewLine> previewJurnalFromOtor(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    String channel = normalizeChannel(stringVal(payload, "channel"));
    BigDecimal nominal = normalizeNominal(decimalVal(payload, "nominal"));
    String keterangan = stringVal(payload, "keterangan");
    if (keterangan == null || keterangan.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot pendapatan tidak punya keterangan.");
    }
    Long coaBankLeafId = longVal(payload, "coaBankLeafId");
    Long coaPenempatanId = longVal(payload, "coaPenempatanId");
    if (coaPenempatanId == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot pendapatan tidak punya COA penempatan.");
    }
    String pendCabang = stringVal(payload, "kodeCabang");
    Long pengajuId = req.getUserPengajuId();
    UserAccount pengaju =
        userAccountRepository
            .findById(pengajuId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.CONFLICT, "Pengaju pendapatan tidak ditemukan."));
    LoanContract loan = null;
    if (TransaksiIncome.CHANNEL_TITIPAN.equals(channel)) {
      loan = requireByNorekForTitipanKeluar(stringVal(payload, "nomorRekeningKredit"));
    }
    String uangCabang = resolveUangCabang(pengaju, loan, channel);
    if (pendCabang == null || pendCabang.isBlank()) {
      pendCabang = resolvePendCabang(pengaju, null);
    }
    masterTransaksiService.requireCompleteForPendapatan(pengajuId, channel);
    Long coaDebitId =
        masterTransaksiService.resolvePendapatanSumberCoaId(pengajuId, channel, coaBankLeafId);
    Long coaCreditId =
        masterTransaksiService.requirePendapatanPenempatanCoaId(
            pengajuId, coaDebitId, coaPenempatanId);
    String txnCode = txnCodeOfPendapatan(channel);
    return new ArrayList<>(
        jurnalPreviewHelper.fromMulti(
            cabangTrxJurnalService.buildPendapatanLines(
                uangCabang,
                pendCabang,
                coaDebitId,
                coaCreditId,
                normalizeNominal(nominal),
                keteranganSistem(txnCode, loan),
                keterangan.trim()),
            JournalEventTypes.TRANSAKSI_INCOME,
            "PENDAPATAN"));
  }

  @Transactional(readOnly = true)
  public boolean needsOtorisasi(Long tellerUserId, BigDecimal nominal) {
    UserLimitsDto lim = hakLimitService.resolveLimits(tellerUserId);
    BigDecimal limit = lim.limitPendapatan();
    if (limit == null) {
      return true;
    }
    return nominal.compareTo(limit) > 0;
  }

  private TransaksiIncomeResponse postPosted(
      Long userTransaksiId,
      LoanContract loan,
      BigDecimal nominal,
      String channel,
      String keterangan,
      Long coaDebitId,
      Long coaCreditId,
      String pendCabang,
      Long otorisasiRequestId) {
    UserAccount poster =
        userAccountRepository
            .findById(userTransaksiId)
            .orElseThrow(
                () ->
                    new ApiException(HttpStatus.CONFLICT, "User transaksi pendapatan tidak ditemukan."));
    String uangCabang = resolveUangCabang(poster, loan, channel);
    if (pendCabang == null || pendCabang.isBlank()) {
      pendCabang = resolvePendCabang(poster, null);
    }

    BigDecimal saldoTitipan = null;
    if (loan != null && TransaksiIncome.CHANNEL_TITIPAN.equals(channel)) {
      ContractBalance balance = requireBalance(loan.getId());
      requireSaldoCukup(balance, nominal);
      balance.setSaldoTitipan(balance.getSaldoTitipan().subtract(nominal));
      balance.touchUpdatedAt();
      balanceRepository.save(balance);
      saldoTitipan = balance.getSaldoTitipan();
    }

    TransaksiIncome income = new TransaksiIncome();
    income.setUserTransaksiId(userTransaksiId);
    if (loan != null) {
      income.setLoanContractId(loan.getId());
      income.setNomorRekeningKredit(loan.getNomorRekeningKredit());
    }
    income.setNominal(nominal);
    income.setChannel(channel);
    income.setKeterangan(keterangan);
    income.setTanggalTransaksi(systemDate());
    income.setStatus(TransaksiIncome.STATUS_POSTED);
    income.setCoaDebitId(coaDebitId);
    income.setCoaCreditId(coaCreditId);
    income.setOtorisasiRequestId(otorisasiRequestId);
    TransaksiIncome saved = incomeRepository.save(income);

    String txnCode = txnCodeOfPendapatan(channel);
    saved.setTxnCode(txnCode);
    saved.setKodeTransaksi(
        TransaksiTxnKodeHelper.assignUnique(
            txnCode, saved.getCreatedAt(), saved.getId(), incomeRepository::existsByKodeTransaksi));
    saved = incomeRepository.save(saved);

    cabangTrxJurnalService.postPendapatan(
        systemDate(),
        JournalEventTypes.TRANSAKSI_INCOME,
        keteranganSistem(txnCode, loan),
        keterangan,
        uangCabang,
        pendCabang,
        coaDebitId,
        coaCreditId,
        nominal,
        JournalEventTypes.SRC_TRANSAKSI_INCOME,
        saved.getId(),
        loan != null ? loan.getId() : null,
        userTransaksiId,
        authorizedByResolver.resolveAuthorizedByUserId(otorisasiRequestId));

    return toResponse(saved, saldoTitipan);
  }

  private String resolveUangCabang(UserAccount poster, LoanContract loan, String channel) {
    if (TransaksiIncome.CHANNEL_TITIPAN.equals(channel)) {
      return cabangTrxJurnalService.resolveKodeCabangNorek(loan);
    }
    return cabangTrxJurnalService.resolveHomePoster(poster);
  }

  private String resolvePendCabang(UserAccount poster, String kodeCabangRaw) {
    if (kodeCabangRaw != null && !kodeCabangRaw.isBlank()) {
      return kodeCabangRaw.trim();
    }
    return cabangTrxJurnalService.resolveHomePoster(poster);
  }

  private static String txnCodeOfPendapatan(String channel) {
    if (TransaksiIncome.CHANNEL_TUNAI.equals(channel)) {
      return TransaksiTxnCodes.PENDAPATAN_TUNAI;
    }
    if (TransaksiIncome.CHANNEL_NON_TUNAI.equals(channel)) {
      return TransaksiTxnCodes.PENDAPATAN_NON_TUNAI;
    }
    return TransaksiTxnCodes.PENDAPATAN_TITIPAN;
  }

  /** Tanpa loan (tunai/non-tunai) → label saja; via titipan → identitas kredit. */
  private String keteranganSistem(String txnCode, LoanContract loan) {
    String label = TransaksiTxnCodes.labelOf(txnCode);
    if (loan == null) {
      return label;
    }
    return label + " " + jurnalKeteranganHelper.kreditAnDebitur(loan);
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
      String channel,
      String keterangan,
      Long coaBankLeafId,
      Long coaPenempatanId,
      String kodeCabangPendapatan,
      Instant decidedAt) {
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.OTOR_TRANSAKSI);
    req.setStatus(status);
    req.setJalur(jalur);
    req.setLoanContractId(loan != null ? loan.getId() : null);
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setSnapshotRingkas(
        buildSnapshotRingkas(
            loan,
            pengaju,
            assignee,
            nominal,
            channel,
            keterangan,
            coaBankLeafId,
            coaPenempatanId,
            kodeCabangPendapatan));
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
      String channel,
      String keterangan,
      Long coaBankLeafId,
      Long coaPenempatanId,
      String kodeCabangPendapatan) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("jenis", HakOtorisasiCodes.OTOR_TRANSAKSI);
    map.put("limitJenis", LimitJenisCodes.PENDAPATAN);
    map.put("channel", channel);
    map.put("nominal", nominal);
    map.put("keterangan", keterangan);
    map.put("coaPenempatanId", coaPenempatanId);
    if (kodeCabangPendapatan != null && !kodeCabangPendapatan.isBlank()) {
      map.put("kodeCabang", kodeCabangPendapatan.trim());
    }
    map.put("tanggalSistem", systemDate().toString());
    if (coaBankLeafId != null) {
      map.put("coaBankLeafId", coaBankLeafId);
    }
    if (loan != null) {
      map.put("loanContractId", loan.getId());
      map.put("nomorRekeningKredit", loan.getNomorRekeningKredit());
      map.put("noReferensiInternal", loan.getNoReferensiInternal());
      map.put("nomorKontrak", loan.getNomorKontrak());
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
      return "{\"limitJenis\":\"PENDAPATAN\",\"channel\":\"" + channel + "\"}";
    }
  }

  private Map<String, Object> parseSnapshot(String json) {
    if (json == null || json.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot pendapatan kosong; tidak bisa Setuju.");
    }
    try {
      return objectMapper.readValue(json, new TypeReference<>() {});
    } catch (JsonProcessingException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot pendapatan tidak valid.");
    }
  }

  private static String stringVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    return v == null ? null : String.valueOf(v);
  }

  private static BigDecimal decimalVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot pendapatan tidak punya " + key + ".");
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
        assigneeUserId, HakOtorisasiCodes.OTOR_TRANSAKSI, nominal, LimitJenisCodes.PENDAPATAN)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "User bukan kandidat otorisasi transaksi dengan limit pendapatan mencukupi.");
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

  private String normalizeChannel(String channel) {
    try {
      return MasterTransaksiService.normalizePendapatanChannel(channel);
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.CONFLICT, ex.getMessage());
    }
  }

  private LoanContract requireByNorekForTitipanKeluar(String norekRaw) {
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

  private TransaksiIncomeResponse toResponseFresh(TransaksiIncome i) {
    BigDecimal saldo = null;
    if (i.getLoanContractId() != null) {
      saldo =
          balanceRepository
              .findById(i.getLoanContractId())
              .map(ContractBalance::getSaldoTitipan)
              .orElse(null);
    }
    return toResponse(i, saldo);
  }

  /**
   * Header cetak bersifat opsional: gagal menyusun header tidak membatalkan pendapatan yang sudah
   * POSTED.
   */
  private PrintValidasiHeader resolvePrintValidasi(TransaksiIncomeResponse income) {
    if (income == null || income.id() == null) {
      return null;
    }
    try {
      return printValidasiService.resolvePendapatanPosted(income.id());
    } catch (RuntimeException ex) {
      return null;
    }
  }

  private TransaksiIncomeResponse toResponse(TransaksiIncome i, BigDecimal saldoTitipan) {
    return new TransaksiIncomeResponse(
        i.getId(),
        i.getLoanContractId(),
        i.getNomorRekeningKredit(),
        i.getNominal(),
        i.getChannel(),
        i.getKeterangan(),
        i.getTanggalTransaksi(),
        i.getStatus(),
        i.getCoaDebitId(),
        i.getCoaCreditId(),
        saldoTitipan,
        i.getTxnCode(),
        i.getKodeTransaksi(),
        i.getCreatedAt());
  }
}
