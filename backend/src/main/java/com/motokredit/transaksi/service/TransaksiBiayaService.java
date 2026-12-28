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
import com.motokredit.transaksi.domain.TransaksiExpense;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.repo.TransaksiExpenseRepository;
import com.motokredit.transaksi.web.dto.CreateTransaksiBiayaRequest;
import com.motokredit.transaksi.web.dto.TransaksiBiayaMutationResponse;
import com.motokredit.transaksi.web.dto.TransaksiExpenseResponse;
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
 * Biaya: penempatan channel TITIPAN / TUNAI / NON_TUNAI (Kredit) + sumber leaf bebas (Debet).
 * Overlimit → OTOR_TRANSAKSI + limitJenis=BIAYA.
 * PHASE 13.5 — tag {@code kode_cabang} + RAK lintas via {@link CabangTrxJurnalService}.
 */
@Service
public class TransaksiBiayaService {

  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final DebiturRepository debiturRepository;
  private final TransaksiExpenseRepository expenseRepository;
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

  public TransaksiBiayaService(
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      DebiturRepository debiturRepository,
      TransaksiExpenseRepository expenseRepository,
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
    this.expenseRepository = expenseRepository;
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
  public List<CoaNodeResponse> listSumberOptions(
      Long tellerUserId, String nomorRekeningKredit, Long coaBankLeafId) {
    String channel;
    try {
      channel = MasterTransaksiService.inferBiayaChannel(nomorRekeningKredit, coaBankLeafId);
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ex.getMessage());
    }
    masterTransaksiService.requireCompleteForBiaya(tellerUserId, channel);
    Long channelCoaId =
        masterTransaksiService.resolveBiayaChannelCoaId(
            tellerUserId, channel, coaBankLeafId);
    return masterTransaksiService.listBiayaSumberOptions(tellerUserId, channelCoaId);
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
  public List<TransaksiExpenseResponse> listHistori(Long tellerUserId, Long loanContractId) {
    List<TransaksiExpense> rows;
    if (loanContractId != null) {
      rows = expenseRepository.findByLoanContractIdOrderByCreatedAtDesc(loanContractId);
    } else {
      rows =
          expenseRepository.findByUserTransaksiIdAndTanggalTransaksiOrderByCreatedAtDesc(
              tellerUserId, systemDate());
    }
    return rows.stream().map(this::toResponseFresh).toList();
  }

  @Transactional
  public TransaksiBiayaMutationResponse create(UserAccount teller, CreateTransaksiBiayaRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request biaya wajib diisi.");
    }

    String keterangan = request.keterangan() == null ? "" : request.keterangan().trim();
    if (keterangan.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Keterangan wajib diisi.");
    }

    String channel;
    try {
      channel =
          MasterTransaksiService.inferBiayaChannel(
              request.nomorRekeningKredit(), request.coaBankLeafId());
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    BigDecimal nominal = normalizeNominal(request.nominal());
    LoanContract loan = null;
    if (TransaksiExpense.CHANNEL_TITIPAN.equals(channel)) {
      loan = requireByNorekForTitipanKeluar(request.nomorRekeningKredit());
      requireSaldoCukup(loan.getId(), nominal);
    }
    if (TransaksiExpense.CHANNEL_TUNAI.equals(channel)) {
      masterTransaksiService.requireSaldoKasTellerCukup(teller.getId(), nominal);
    } else if (TransaksiExpense.CHANNEL_NON_TUNAI.equals(channel)) {
      masterTransaksiService.requireSaldoGiroCukup(request.coaBankLeafId(), nominal);
    }

    String uangCabang = resolveUangCabang(teller, loan, channel);
    String bebanCabang = resolveBebanCabang(teller, request.kodeCabang());
    cabangTrxJurnalService.assertCabangSiapUntukTag(uangCabang, bebanCabang);

    masterTransaksiService.requireCompleteForBiaya(teller.getId(), channel);
    Long coaChannelId =
        masterTransaksiService.resolveBiayaChannelCoaId(
            teller.getId(), channel, request.coaBankLeafId());
    Long coaSumberId =
        masterTransaksiService.requireBiayaSumberCoaId(
            teller.getId(), coaChannelId, request.coaSumberId());
    // Sumber dana (Debet) tidak boleh negatif setelah jurnal.
    masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
        teller.getId(), coaSumberId, nominal, BigDecimal.ZERO);

    // Jurnal biaya: Dr = sumber bebas, Cr = channel
    Long coaDebitId = coaSumberId;
    Long coaCreditId = coaChannelId;

    if (!needsOtorisasi(teller.getId(), nominal)) {
      TransaksiExpenseResponse expense =
          postPosted(
              teller.getId(),
              loan,
              nominal,
              channel,
              keterangan,
              coaDebitId,
              coaCreditId,
              bebanCabang,
              null);
      return TransaksiBiayaMutationResponse.posted(
          "Biaya berhasil dicatat.", expense, resolvePrintValidasi(expense));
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
              request.coaSumberId(),
              bebanCabang,
              null);
      return TransaksiBiayaMutationResponse.menunggu(
          "Permintaan otorisasi biaya berhasil dikirim.", toRequestResponse(saved));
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
            request.coaSumberId(),
            bebanCabang,
            now);
    writeSnapshot(saved, OtorisasiKeputusan.SETUJU, teller.getId(), assignee.getId(), null);

    TransaksiExpenseResponse expense =
        postPosted(
            teller.getId(),
            loan,
            nominal,
            channel,
            keterangan,
            coaDebitId,
            coaCreditId,
            bebanCabang,
            saved.getId());
    return TransaksiBiayaMutationResponse.posted(
        "Otorisasi langsung berhasil (Setuju). Biaya POSTED.",
        expense,
        resolvePrintValidasi(expense));
  }

  @Transactional
  public TransaksiExpenseResponse applyOtorSetuju(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    String channel = normalizeChannel(stringVal(payload, "channel"));
    BigDecimal nominal = normalizeNominal(decimalVal(payload, "nominal"));
    String keterangan = stringVal(payload, "keterangan");
    if (keterangan == null || keterangan.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot biaya tidak punya keterangan.");
    }
    Long coaBankLeafId = longVal(payload, "coaBankLeafId");
    Long coaSumberId = longVal(payload, "coaSumberId");
    if (coaSumberId == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot biaya tidak punya COA sumber.");
    }
    String bebanCabang = stringVal(payload, "kodeCabang");

    Long pengajuId = req.getUserPengajuId();
    UserAccount pengaju =
        userAccountRepository
            .findById(pengajuId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.CONFLICT, "Pengaju biaya tidak ditemukan."));
    LoanContract loan = null;
    if (TransaksiExpense.CHANNEL_TITIPAN.equals(channel)) {
      loan = requireByNorekForTitipanKeluar(stringVal(payload, "nomorRekeningKredit"));
      requireSaldoCukup(loan.getId(), nominal);
    }
    if (TransaksiExpense.CHANNEL_TUNAI.equals(channel)) {
      masterTransaksiService.requireSaldoKasTellerCukup(pengajuId, nominal);
    } else if (TransaksiExpense.CHANNEL_NON_TUNAI.equals(channel)) {
      masterTransaksiService.requireSaldoGiroCukup(coaBankLeafId, nominal);
    }

    String uangCabang = resolveUangCabang(pengaju, loan, channel);
    if (bebanCabang == null || bebanCabang.isBlank()) {
      bebanCabang = resolveBebanCabang(pengaju, null);
    }
    cabangTrxJurnalService.assertCabangSiapUntukTag(uangCabang, bebanCabang);

    masterTransaksiService.requireCompleteForBiaya(pengajuId, channel);
    Long coaChannelId =
        masterTransaksiService.resolveBiayaChannelCoaId(pengajuId, channel, coaBankLeafId);
    Long coaDebitId =
        masterTransaksiService.requireBiayaSumberCoaId(pengajuId, coaChannelId, coaSumberId);
    masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
        pengajuId, coaDebitId, nominal, BigDecimal.ZERO);
    Long coaCreditId = coaChannelId;

    return postPosted(
        pengajuId,
        loan,
        nominal,
        channel,
        keterangan.trim(),
        coaDebitId,
        coaCreditId,
        bebanCabang,
        req.getId());
  }

  /** Dry-run jurnal biaya dari snapshot otor — tanpa POST/saldo/GL. */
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
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot biaya tidak punya keterangan.");
    }
    Long coaBankLeafId = longVal(payload, "coaBankLeafId");
    Long coaSumberId = longVal(payload, "coaSumberId");
    if (coaSumberId == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot biaya tidak punya COA sumber.");
    }
    String bebanCabang = stringVal(payload, "kodeCabang");
    Long pengajuId = req.getUserPengajuId();
    UserAccount pengaju =
        userAccountRepository
            .findById(pengajuId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.CONFLICT, "Pengaju biaya tidak ditemukan."));
    LoanContract loan = null;
    if (TransaksiExpense.CHANNEL_TITIPAN.equals(channel)) {
      loan = requireByNorekForTitipanKeluar(stringVal(payload, "nomorRekeningKredit"));
    }
    String uangCabang = resolveUangCabang(pengaju, loan, channel);
    if (bebanCabang == null || bebanCabang.isBlank()) {
      bebanCabang = resolveBebanCabang(pengaju, null);
    }
    masterTransaksiService.requireCompleteForBiaya(pengajuId, channel);
    Long coaChannelId =
        masterTransaksiService.resolveBiayaChannelCoaId(pengajuId, channel, coaBankLeafId);
    Long coaDebitId =
        masterTransaksiService.requireBiayaSumberCoaId(pengajuId, coaChannelId, coaSumberId);
    Long coaCreditId = coaChannelId;
    String txnCode = txnCodeOfBiaya(channel);
    return new ArrayList<>(
        jurnalPreviewHelper.fromMulti(
            cabangTrxJurnalService.buildBiayaLines(
                uangCabang,
                bebanCabang,
                coaCreditId,
                coaDebitId,
                normalizeNominal(nominal),
                keteranganSistem(txnCode, loan),
                keterangan.trim()),
            JournalEventTypes.TRANSAKSI_EXPENSE,
            "BIAYA"));
  }

  @Transactional(readOnly = true)
  public boolean needsOtorisasi(Long tellerUserId, BigDecimal nominal) {
    UserLimitsDto lim = hakLimitService.resolveLimits(tellerUserId);
    BigDecimal limit = lim.limitBiaya();
    if (limit == null) {
      return true;
    }
    return nominal.compareTo(limit) > 0;
  }

  private TransaksiExpenseResponse postPosted(
      Long userTransaksiId,
      LoanContract loan,
      BigDecimal nominal,
      String channel,
      String keterangan,
      Long coaDebitId,
      Long coaCreditId,
      String bebanCabang,
      Long otorisasiRequestId) {
    UserAccount poster =
        userAccountRepository
            .findById(userTransaksiId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.CONFLICT, "User transaksi biaya tidak ditemukan."));
    String uangCabang = resolveUangCabang(poster, loan, channel);
    if (bebanCabang == null || bebanCabang.isBlank()) {
      bebanCabang = resolveBebanCabang(poster, null);
    }

    BigDecimal saldoTitipan = null;
    if (loan != null && TransaksiExpense.CHANNEL_TITIPAN.equals(channel)) {
      ContractBalance balance = requireBalance(loan.getId());
      requireSaldoCukup(balance, nominal);
      balance.setSaldoTitipan(balance.getSaldoTitipan().subtract(nominal));
      balance.touchUpdatedAt();
      balanceRepository.save(balance);
      saldoTitipan = balance.getSaldoTitipan();
    }

    TransaksiExpense expense = new TransaksiExpense();
    expense.setUserTransaksiId(userTransaksiId);
    if (loan != null) {
      expense.setLoanContractId(loan.getId());
      expense.setNomorRekeningKredit(loan.getNomorRekeningKredit());
    }
    expense.setNominal(nominal);
    expense.setChannel(channel);
    expense.setKeterangan(keterangan);
    expense.setTanggalTransaksi(systemDate());
    expense.setStatus(TransaksiExpense.STATUS_POSTED);
    expense.setCoaDebitId(coaDebitId);
    expense.setCoaCreditId(coaCreditId);
    expense.setOtorisasiRequestId(otorisasiRequestId);
    TransaksiExpense saved = expenseRepository.save(expense);

    String txnCode = txnCodeOfBiaya(channel);
    saved.setTxnCode(txnCode);
    saved.setKodeTransaksi(
        TransaksiTxnKodeHelper.assignUnique(
            txnCode, saved.getCreatedAt(), saved.getId(), expenseRepository::existsByKodeTransaksi));
    saved = expenseRepository.save(saved);

    cabangTrxJurnalService.postBiaya(
        systemDate(),
        JournalEventTypes.TRANSAKSI_EXPENSE,
        keteranganSistem(txnCode, loan),
        keterangan,
        uangCabang,
        bebanCabang,
        coaCreditId,
        coaDebitId,
        nominal,
        JournalEventTypes.SRC_TRANSAKSI_EXPENSE,
        saved.getId(),
        loan != null ? loan.getId() : null,
        userTransaksiId,
        authorizedByResolver.resolveAuthorizedByUserId(otorisasiRequestId));

    return toResponse(saved, saldoTitipan);
  }

  private String resolveUangCabang(UserAccount poster, LoanContract loan, String channel) {
    if (TransaksiExpense.CHANNEL_TITIPAN.equals(channel)) {
      return cabangTrxJurnalService.resolveKodeCabangNorek(loan);
    }
    return cabangTrxJurnalService.resolveHomePoster(poster);
  }

  private String resolveBebanCabang(UserAccount poster, String kodeCabangRaw) {
    if (kodeCabangRaw != null && !kodeCabangRaw.isBlank()) {
      return kodeCabangRaw.trim();
    }
    return cabangTrxJurnalService.resolveHomePoster(poster);
  }

  private static String txnCodeOfBiaya(String channel) {
    if (TransaksiExpense.CHANNEL_TUNAI.equals(channel)) {
      return TransaksiTxnCodes.BIAYA_TUNAI;
    }
    if (TransaksiExpense.CHANNEL_NON_TUNAI.equals(channel)) {
      return TransaksiTxnCodes.BIAYA_NON_TUNAI;
    }
    return TransaksiTxnCodes.BIAYA_TITIPAN;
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
      Long coaSumberId,
      String kodeCabangBiaya,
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
            coaSumberId,
            kodeCabangBiaya));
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
      Long coaSumberId,
      String kodeCabangBiaya) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("jenis", HakOtorisasiCodes.OTOR_TRANSAKSI);
    map.put("limitJenis", LimitJenisCodes.BIAYA);
    map.put("channel", channel);
    map.put("nominal", nominal);
    map.put("keterangan", keterangan);
    map.put("coaSumberId", coaSumberId);
    if (kodeCabangBiaya != null && !kodeCabangBiaya.isBlank()) {
      map.put("kodeCabang", kodeCabangBiaya.trim());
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
      return "{\"limitJenis\":\"BIAYA\",\"channel\":\"" + channel + "\"}";
    }
  }

  private Map<String, Object> parseSnapshot(String json) {
    if (json == null || json.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot biaya kosong; tidak bisa Setuju.");
    }
    try {
      return objectMapper.readValue(json, new TypeReference<>() {});
    } catch (JsonProcessingException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot biaya tidak valid.");
    }
  }

  private static String stringVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    return v == null ? null : String.valueOf(v);
  }

  private static BigDecimal decimalVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot biaya tidak punya " + key + ".");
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
        assigneeUserId, HakOtorisasiCodes.OTOR_TRANSAKSI, nominal, LimitJenisCodes.BIAYA)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "User bukan kandidat otorisasi transaksi dengan limit biaya mencukupi.");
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
      return MasterTransaksiService.normalizeBiayaChannel(channel);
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

  private TransaksiExpenseResponse toResponseFresh(TransaksiExpense e) {
    BigDecimal saldo = null;
    if (e.getLoanContractId() != null) {
      saldo =
          balanceRepository
              .findById(e.getLoanContractId())
              .map(ContractBalance::getSaldoTitipan)
              .orElse(null);
    }
    return toResponse(e, saldo);
  }

  /**
   * Header cetak bersifat opsional: gagal menyusun header tidak membatalkan biaya yang sudah
   * POSTED.
   */
  private PrintValidasiHeader resolvePrintValidasi(TransaksiExpenseResponse expense) {
    if (expense == null || expense.id() == null) {
      return null;
    }
    try {
      return printValidasiService.resolveBiayaPosted(expense.id());
    } catch (RuntimeException ex) {
      return null;
    }
  }

  private TransaksiExpenseResponse toResponse(TransaksiExpense e, BigDecimal saldoTitipan) {
    return new TransaksiExpenseResponse(
        e.getId(),
        e.getLoanContractId(),
        e.getNomorRekeningKredit(),
        e.getNominal(),
        e.getChannel(),
        e.getKeterangan(),
        e.getTanggalTransaksi(),
        e.getStatus(),
        e.getCoaDebitId(),
        e.getCoaCreditId(),
        saldoTitipan,
        e.getTxnCode(),
        e.getKodeTransaksi(),
        e.getCreatedAt());
  }
}
