package com.motokredit.teller.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.otorisasi.domain.OtorisasiJalur;
import com.motokredit.otorisasi.domain.OtorisasiKeputusan;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.domain.OtorisasiSnapshot;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import com.motokredit.otorisasi.service.OtorisasiKandidatService;
import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.teller.domain.TellerDeposit;
import com.motokredit.teller.domain.TellerExpense;
import com.motokredit.teller.domain.TellerIncome;
import com.motokredit.teller.domain.TellerKasKasanah;
import com.motokredit.teller.domain.TellerReversal;
import com.motokredit.teller.domain.TellerTransfer;
import com.motokredit.teller.domain.TellerTxnCodes;
import com.motokredit.teller.domain.TellerWithdrawal;
import com.motokredit.teller.repo.TellerDepositRepository;
import com.motokredit.teller.repo.TellerExpenseRepository;
import com.motokredit.teller.repo.TellerIncomeRepository;
import com.motokredit.teller.repo.TellerKasKasanahRepository;
import com.motokredit.teller.repo.TellerReversalRepository;
import com.motokredit.teller.repo.TellerTransferRepository;
import com.motokredit.teller.repo.TellerWithdrawalRepository;
import com.motokredit.teller.web.dto.CreateTellerReversalRequest;
import com.motokredit.teller.web.dto.TellerReversalLookupResponse;
import com.motokredit.teller.web.dto.TellerReversalMutationResponse;
import com.motokredit.teller.web.dto.TellerReversalResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Unified reversal by kode transaksi (XX…ZZ). Bukti di {@code teller_reversals} (txn_code=14).
 * Overlimit → OTOR_REVERSAL. Reversal tidak bisa di-reversal.
 */
@Service
public class TellerReversalService {

  private static final Set<String> BLOCKING_REV_STATUS =
      Set.of(TellerReversal.STATUS_MENUNGGU_OTOR, TellerReversal.STATUS_POSTED);

  private final TellerDepositRepository depositRepository;
  private final TellerWithdrawalRepository withdrawalRepository;
  private final TellerTransferRepository transferRepository;
  private final TellerIncomeRepository incomeRepository;
  private final TellerExpenseRepository expenseRepository;
  private final TellerKasKasanahRepository kasKasanahRepository;
  private final TellerReversalRepository reversalRepository;
  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final DebiturRepository debiturRepository;
  private final HakLimitService hakLimitService;
  private final OtorisasiKandidatService kandidatService;
  private final OtorisasiRequestRepository requestRepository;
  private final OtorisasiSnapshotRepository snapshotRepository;
  private final UserAccountRepository userAccountRepository;
  private final PasswordEncoder passwordEncoder;
  private final ObjectMapper objectMapper;
  private final SystemDateService systemDateService;
  private final JurnalService jurnalService;

  public TellerReversalService(
      TellerDepositRepository depositRepository,
      TellerWithdrawalRepository withdrawalRepository,
      TellerTransferRepository transferRepository,
      TellerIncomeRepository incomeRepository,
      TellerExpenseRepository expenseRepository,
      TellerKasKasanahRepository kasKasanahRepository,
      TellerReversalRepository reversalRepository,
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      DebiturRepository debiturRepository,
      HakLimitService hakLimitService,
      OtorisasiKandidatService kandidatService,
      OtorisasiRequestRepository requestRepository,
      OtorisasiSnapshotRepository snapshotRepository,
      UserAccountRepository userAccountRepository,
      PasswordEncoder passwordEncoder,
      ObjectMapper objectMapper,
      SystemDateService systemDateService,
      JurnalService jurnalService) {
    this.depositRepository = depositRepository;
    this.withdrawalRepository = withdrawalRepository;
    this.transferRepository = transferRepository;
    this.incomeRepository = incomeRepository;
    this.expenseRepository = expenseRepository;
    this.kasKasanahRepository = kasKasanahRepository;
    this.reversalRepository = reversalRepository;
    this.loanContractRepository = loanContractRepository;
    this.balanceRepository = balanceRepository;
    this.debiturRepository = debiturRepository;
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
  public TellerReversalLookupResponse lookup(UserAccount teller, String kodeRaw) {
    SourceCtx src = resolveSource(kodeRaw, teller.getId(), false);
    return toLookup(src);
  }

  @Transactional
  public TellerReversalMutationResponse create(
      UserAccount pengaju, CreateTellerReversalRequest request) {
    if (request == null || request.kode() == null || request.kode().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode transaksi wajib diisi.");
    }
    String alasan = request.alasan() == null ? "" : request.alasan().trim();
    if (alasan.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Alasan reversal wajib diisi.");
    }

    SourceCtx src = resolveSource(request.kode(), pengaju.getId(), true);

    if (!needsOtorisasi(pengaju.getId(), src.nominal())) {
      TellerReversalResponse body = applyPosted(src, pengaju.getId(), alasan, null, null);
      return TellerReversalMutationResponse.posted(
          "Reversal berhasil. Efek transaksi sumber dibatalkan.", body);
    }

    if (request.assigneeUserId() == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nominal melebihi limit reversal. Pilih tukang otor.");
    }

    UserAccount assignee = requireKandidatAssignee(request.assigneeUserId(), src.nominal());
    String jalur = normalizeJalur(request.jalur());

    if (OtorisasiJalur.REMOTE.equals(jalur)) {
      TellerReversal pending = newPending(src, pengaju.getId(), alasan);
      OtorisasiRequest saved =
          createRequest(
              OtorisasiRequestStatus.MENUNGGU,
              OtorisasiJalur.REMOTE,
              pengaju,
              assignee,
              src,
              alasan,
              pending.getId(),
              null);
      pending.setOtorisasiRequestId(saved.getId());
      pending.touchUpdatedAt();
      reversalRepository.save(pending);
      return TellerReversalMutationResponse.menunggu(
          "Permintaan otorisasi reversal berhasil dikirim. Efek belum diterapkan.",
          toResponse(pending),
          toRequestResponse(saved));
    }

    verifyAssigneePassword(assignee, request.password());
    Instant now = Instant.now();
    TellerReversal pending = newPending(src, pengaju.getId(), alasan);
    OtorisasiRequest saved =
        createRequest(
            OtorisasiRequestStatus.DISETUJUI,
            OtorisasiJalur.MEJA,
            pengaju,
            assignee,
            src,
            alasan,
            pending.getId(),
            now);
    writeSnapshot(saved, OtorisasiKeputusan.SETUJU, pengaju.getId(), assignee.getId(), null);
    pending.setOtorisasiRequestId(saved.getId());
    pending.touchUpdatedAt();
    reversalRepository.save(pending);

    TellerReversalResponse body =
        applyPosted(src, pengaju.getId(), alasan, saved.getId(), pending);
    return TellerReversalMutationResponse.posted(
        "Otorisasi langsung berhasil (Setuju). Reversal POSTED.", body);
  }

  @Transactional
  public TellerReversalResponse applyOtorSetuju(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_REVERSAL.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan OTOR_REVERSAL.");
    }
    TellerReversal pending =
        reversalRepository
            .findByOtorisasiRequestId(req.getId())
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.CONFLICT,
                        "Bukti reversal tidak ditemukan untuk request otorisasi ini."));
    if (!TellerReversal.STATUS_MENUNGGU_OTOR.equals(pending.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Reversal sudah diproses (status: " + pending.getStatus() + ").");
    }

    SourceCtx src =
        resolveSource(pending.getSourceKodeTransaksi(), pending.getUserPengajuId(), true);
    return applyPosted(
        src, pending.getUserPengajuId(), pending.getAlasan(), req.getId(), pending);
  }

  @Transactional
  public void applyOtorTolak(OtorisasiRequest req) {
    updatePendingStatus(req, TellerReversal.STATUS_DITOLAK);
  }

  @Transactional
  public void applyOtorRevisi(OtorisasiRequest req) {
    updatePendingStatus(req, TellerReversal.STATUS_REVISI);
  }

  @Transactional(readOnly = true)
  public boolean needsOtorisasi(Long tellerUserId, BigDecimal nominal) {
    UserLimitsDto lim = hakLimitService.resolveLimits(tellerUserId);
    BigDecimal limit = lim.limitReversal();
    if (limit == null) {
      return true;
    }
    return nominal.compareTo(limit) > 0;
  }

  private void updatePendingStatus(OtorisasiRequest req, String newStatus) {
    if (req == null || !HakOtorisasiCodes.OTOR_REVERSAL.equals(req.getJenis())) {
      return;
    }
    reversalRepository
        .findByOtorisasiRequestId(req.getId())
        .ifPresent(
            rev -> {
              if (TellerReversal.STATUS_MENUNGGU_OTOR.equals(rev.getStatus())) {
                rev.setStatus(newStatus);
                rev.touchUpdatedAt();
                reversalRepository.save(rev);
              }
            });
  }

  private TellerReversalResponse applyPosted(
      SourceCtx src,
      Long pengajuId,
      String alasan,
      Long otorisasiRequestId,
      TellerReversal existingPending) {
    applySourceEffects(src);

    Long mirrorDebit = src.coaCreditId();
    Long mirrorCredit = src.coaDebitId();
    boolean sameCoa =
        mirrorDebit != null && mirrorCredit != null && mirrorDebit.equals(mirrorCredit);

    TellerReversal rev;
    if (existingPending != null) {
      rev = existingPending;
      rev.setStatus(TellerReversal.STATUS_POSTED);
      rev.setCoaDebitId(mirrorDebit);
      rev.setCoaCreditId(mirrorCredit);
      if (otorisasiRequestId != null) {
        rev.setOtorisasiRequestId(otorisasiRequestId);
      }
      rev.touchUpdatedAt();
    } else {
      rev = new TellerReversal();
      rev.setTxnCode(TellerTxnCodes.REVERSAL);
      rev.setSourceTxnCode(src.txnCode());
      rev.setSourceTable(src.sourceTable());
      rev.setSourceId(src.sourceId());
      rev.setSourceKodeTransaksi(src.kodeTransaksi());
      rev.setUserPengajuId(pengajuId);
      rev.setLoanContractId(src.loanContractId());
      rev.setNominal(src.nominal());
      rev.setAlasan(alasan);
      rev.setStatus(TellerReversal.STATUS_POSTED);
      rev.setCoaDebitId(mirrorDebit);
      rev.setCoaCreditId(mirrorCredit);
      rev.setOtorisasiRequestId(otorisasiRequestId);
    }

    // Assign kode setelah id ada
    if (rev.getKodeTransaksi() == null || rev.getKodeTransaksi().isBlank()) {
      rev.setKodeTransaksi(null);
    }
    TellerReversal saved = reversalRepository.save(rev);
    if (saved.getKodeTransaksi() == null || saved.getKodeTransaksi().isBlank()) {
      String kode =
          TellerTxnKodeHelper.assignUnique(
              TellerTxnCodes.REVERSAL,
              saved.getCreatedAt(),
              saved.getId(),
              reversalRepository::existsByKodeTransaksi);
      saved.setKodeTransaksi(kode);
      saved = reversalRepository.save(saved);
    }

    String ketSistem =
        "Reversal — "
            + TellerTxnCodes.labelOf(src.txnCode())
            + " ("
            + src.kodeTransaksi()
            + ")";
    jurnalService.postPair(
        systemDate(),
        JournalEventTypes.TELLER_REVERSAL,
        ketSistem,
        alasan,
        mirrorDebit,
        mirrorCredit,
        src.nominal(),
        JournalEventTypes.SRC_TELLER_REVERSAL,
        saved.getId(),
        src.loanContractId(),
        null,
        pengajuId,
        sameCoa);

    return toResponse(saved);
  }

  private void applySourceEffects(SourceCtx src) {
    switch (src.sourceTable()) {
      case TellerReversal.SRC_DEPOSIT -> {
        TellerDeposit d =
            depositRepository
                .findById(src.sourceId())
                .orElseThrow(
                    () -> new ApiException(HttpStatus.CONFLICT, "Setoran sumber tidak ditemukan."));
        ContractBalance bal = requireBalance(d.getLoanContractId());
        bal.setSaldoTitipan(bal.getSaldoTitipan().subtract(d.getNominal()));
        bal.touchUpdatedAt();
        balanceRepository.save(bal);
        d.setStatus(TellerDeposit.STATUS_REVERSED);
        d.touchUpdatedAt();
        depositRepository.save(d);
      }
      case TellerReversal.SRC_WITHDRAWAL -> {
        TellerWithdrawal w =
            withdrawalRepository
                .findById(src.sourceId())
                .orElseThrow(
                    () ->
                        new ApiException(HttpStatus.CONFLICT, "Penarikan sumber tidak ditemukan."));
        ContractBalance bal = requireBalance(w.getLoanContractId());
        bal.setSaldoTitipan(bal.getSaldoTitipan().add(w.getNominal()));
        bal.touchUpdatedAt();
        balanceRepository.save(bal);
        w.setStatus(TellerWithdrawal.STATUS_REVERSED);
        w.touchUpdatedAt();
        withdrawalRepository.save(w);
      }
      case TellerReversal.SRC_TRANSFER -> {
        TellerTransfer t =
            transferRepository
                .findById(src.sourceId())
                .orElseThrow(
                    () ->
                        new ApiException(
                            HttpStatus.CONFLICT, "Pemindahbukuan sumber tidak ditemukan."));
        ContractBalance balSumber = requireBalance(t.getLoanContractIdSumber());
        ContractBalance balTujuan = requireBalance(t.getLoanContractIdTujuan());
        balSumber.setSaldoTitipan(balSumber.getSaldoTitipan().add(t.getNominal()));
        balTujuan.setSaldoTitipan(balTujuan.getSaldoTitipan().subtract(t.getNominal()));
        balSumber.touchUpdatedAt();
        balTujuan.touchUpdatedAt();
        balanceRepository.save(balSumber);
        balanceRepository.save(balTujuan);
        t.setStatus(TellerTransfer.STATUS_REVERSED);
        t.touchUpdatedAt();
        transferRepository.save(t);
      }
      case TellerReversal.SRC_INCOME -> {
        TellerIncome row =
            incomeRepository
                .findById(src.sourceId())
                .orElseThrow(
                    () ->
                        new ApiException(
                            HttpStatus.CONFLICT, "Pendapatan sumber tidak ditemukan."));
        if (TellerIncome.CHANNEL_TITIPAN.equals(row.getChannel()) && row.getLoanContractId() != null) {
          ContractBalance bal = requireBalance(row.getLoanContractId());
          bal.setSaldoTitipan(bal.getSaldoTitipan().add(row.getNominal()));
          bal.touchUpdatedAt();
          balanceRepository.save(bal);
        }
        row.setStatus(TellerIncome.STATUS_REVERSED);
        row.touchUpdatedAt();
        incomeRepository.save(row);
      }
      case TellerReversal.SRC_EXPENSE -> {
        TellerExpense row =
            expenseRepository
                .findById(src.sourceId())
                .orElseThrow(
                    () -> new ApiException(HttpStatus.CONFLICT, "Biaya sumber tidak ditemukan."));
        if (TellerExpense.CHANNEL_TITIPAN.equals(row.getChannel())
            && row.getLoanContractId() != null) {
          ContractBalance bal = requireBalance(row.getLoanContractId());
          bal.setSaldoTitipan(bal.getSaldoTitipan().add(row.getNominal()));
          bal.touchUpdatedAt();
          balanceRepository.save(bal);
        }
        row.setStatus(TellerExpense.STATUS_REVERSED);
        row.touchUpdatedAt();
        expenseRepository.save(row);
      }
      case TellerReversal.SRC_KAS_KASANAH -> {
        TellerKasKasanah row =
            kasKasanahRepository
                .findById(src.sourceId())
                .orElseThrow(
                    () ->
                        new ApiException(
                            HttpStatus.CONFLICT, "Kas Kasanah sumber tidak ditemukan."));
        row.setStatus(TellerKasKasanah.STATUS_REVERSED);
        row.touchUpdatedAt();
        kasKasanahRepository.save(row);
      }
      default ->
          throw new ApiException(
              HttpStatus.CONFLICT, "Jenis sumber reversal tidak dikenali: " + src.sourceTable());
    }
  }

  private TellerReversal newPending(SourceCtx src, Long pengajuId, String alasan) {
    TellerReversal rev = new TellerReversal();
    rev.setTxnCode(TellerTxnCodes.REVERSAL);
    rev.setKodeTransaksi(null);
    rev.setSourceTxnCode(src.txnCode());
    rev.setSourceTable(src.sourceTable());
    rev.setSourceId(src.sourceId());
    rev.setSourceKodeTransaksi(src.kodeTransaksi());
    rev.setUserPengajuId(pengajuId);
    rev.setLoanContractId(src.loanContractId());
    rev.setNominal(src.nominal());
    rev.setAlasan(alasan);
    rev.setStatus(TellerReversal.STATUS_MENUNGGU_OTOR);
    TellerReversal saved = reversalRepository.save(rev);
    String kode =
        TellerTxnKodeHelper.assignUnique(
            TellerTxnCodes.REVERSAL,
            saved.getCreatedAt(),
            saved.getId(),
            reversalRepository::existsByKodeTransaksi);
    saved.setKodeTransaksi(kode);
    return reversalRepository.save(saved);
  }

  /**
   * @param requireEligible true → throw jika tidak eligible; false → isi ineligibleReason di
   *     context untuk lookup
   */
  private SourceCtx resolveSource(String kodeRaw, Long loginUserId, boolean requireEligible) {
    var parsed = TellerTxnKodeHelper.parse(kodeRaw);
    String kode = parsed.full();

    if (TellerTxnCodes.REVERSAL.equals(parsed.xx())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Transaksi Reversal (kode 14) tidak dapat di-reversal lagi.");
    }
    if (!TellerTxnCodes.isReversibleSource(parsed.xx())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Jenis transaksi (XX=" + parsed.xx() + ") tidak dapat di-reversal.");
    }

    SourceCtx found = findByKode(kode);
    if (found == null) {
      throw new ApiException(
          HttpStatus.NOT_FOUND,
          "Transaksi dengan kode tersebut tidak ditemukan. Pastikan kode benar dan transaksi sudah POSTED.");
    }

    String reason = null;
    if (!loginUserId.equals(found.userTellerId())) {
      reason = "Hanya transaksi milik Anda yang dapat di-reversal.";
    } else if (!"POSTED".equals(found.status())) {
      reason = "Transaksi sudah di-reversal atau status tidak eligible.";
    } else if (found.tanggal() == null || !systemDate().equals(found.tanggal())) {
      reason = "Reversal hanya untuk transaksi tanggal sistem hari ini.";
    } else if (found.kodeTransaksi() == null || found.kodeTransaksi().isBlank()) {
      reason = "Transaksi tidak punya kode; tidak dapat di-reversal.";
    } else if (hasBlockingReversal(found.sourceTable(), found.sourceId())) {
      reason = "Transaksi ini sudah di-reversal atau masih menunggu otorisasi reversal.";
    } else if (found.coaDebitId() == null || found.coaCreditId() == null) {
      reason = "Snapshot COA transaksi sumber tidak lengkap; tidak bisa mirror jurnal.";
    }

    if (reason != null) {
      if (requireEligible) {
        throw new ApiException(
            reason.startsWith("Hanya") ? HttpStatus.FORBIDDEN : HttpStatus.CONFLICT, reason);
      }
      return found.withIneligible(reason);
    }
    return found.withEligible();
  }

  private SourceCtx findByKode(String kode) {
    var dep = depositRepository.findByKodeTransaksi(kode);
    if (dep.isPresent()) {
      TellerDeposit d = dep.get();
      return SourceCtx.fromDeposit(d);
    }
    var wd = withdrawalRepository.findByKodeTransaksi(kode);
    if (wd.isPresent()) {
      return SourceCtx.fromWithdrawal(wd.get());
    }
    var tr = transferRepository.findByKodeTransaksi(kode);
    if (tr.isPresent()) {
      return SourceCtx.fromTransfer(tr.get());
    }
    var inc = incomeRepository.findByKodeTransaksi(kode);
    if (inc.isPresent()) {
      return SourceCtx.fromIncome(inc.get());
    }
    var exp = expenseRepository.findByKodeTransaksi(kode);
    if (exp.isPresent()) {
      return SourceCtx.fromExpense(exp.get());
    }
    var kas = kasKasanahRepository.findByKodeTransaksi(kode);
    if (kas.isPresent()) {
      return SourceCtx.fromKas(kas.get());
    }
    return null;
  }

  private boolean hasBlockingReversal(String sourceTable, Long sourceId) {
    return reversalRepository.existsBySourceTableAndSourceIdAndStatusIn(
        sourceTable, sourceId, BLOCKING_REV_STATUS);
  }

  private TellerReversalLookupResponse toLookup(SourceCtx src) {
    String nomorKontrak = null;
    String cif = null;
    String nama = null;
    if (src.loanContractId() != null) {
      LoanContract loan = loanContractRepository.findById(src.loanContractId()).orElse(null);
      if (loan != null) {
        nomorKontrak = loan.getNomorKontrak();
        Debitur deb = debiturRepository.findById(loan.getDebtorId()).orElse(null);
        if (deb != null) {
          cif = deb.getCif();
          nama = deb.getNamaLengkap();
        }
      }
    }
    return new TellerReversalLookupResponse(
        src.kodeTransaksi(),
        src.txnCode(),
        TellerTxnCodes.labelOf(src.txnCode()),
        src.sourceTable(),
        src.sourceId(),
        src.status(),
        src.tanggal(),
        src.nominal(),
        src.keterangan(),
        src.userTellerId(),
        src.channelOrMetode(),
        src.norek(),
        src.norekSumber(),
        src.norekTujuan(),
        src.coaDebitId(),
        src.coaCreditId(),
        src.loanContractId(),
        nomorKontrak,
        cif,
        nama,
        src.eligible(),
        src.ineligibleReason(),
        src.createdAt());
  }

  private OtorisasiRequest createRequest(
      String status,
      String jalur,
      UserAccount pengaju,
      UserAccount assignee,
      SourceCtx src,
      String alasan,
      Long reversalId,
      Instant decidedAt) {
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.OTOR_REVERSAL);
    req.setStatus(status);
    req.setJalur(jalur);
    req.setLoanContractId(src.loanContractId());
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setSnapshotRingkas(buildSnapshotRingkas(pengaju, assignee, src, alasan, reversalId));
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
      SourceCtx src,
      String alasan,
      Long reversalId) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("jenis", HakOtorisasiCodes.OTOR_REVERSAL);
    map.put("reversalId", reversalId);
    map.put("kode", src.kodeTransaksi());
    map.put("sourceTable", src.sourceTable());
    map.put("sourceId", src.sourceId());
    map.put("sourceTxnCode", src.txnCode());
    map.put("loanContractId", src.loanContractId());
    map.put("nominal", src.nominal());
    map.put("alasan", alasan);
    map.put("tanggalSistem", systemDate().toString());
    if (pengaju != null) {
      map.put("pengajuId", pengaju.getId());
      map.put("pengajuUsername", pengaju.getUsername());
    }
    if (assignee != null) {
      map.put("assigneeId", assignee.getId());
      map.put("assigneeUsername", assignee.getUsername());
    }
    try {
      return objectMapper.writeValueAsString(map);
    } catch (JsonProcessingException e) {
      return "{\"kode\":\"" + src.kodeTransaksi() + "\"}";
    }
  }

  private UserAccount requireKandidatAssignee(Long assigneeUserId, BigDecimal nominal) {
    if (!kandidatService.isKandidatDenganLimit(
        assigneeUserId, HakOtorisasiCodes.OTOR_REVERSAL, nominal)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "User bukan kandidat otorisasi OTOR_REVERSAL dengan limit mencukupi.");
    }
    return userAccountRepository
        .findById(assigneeUserId)
        .orElseThrow(
            () -> new ApiException(HttpStatus.BAD_REQUEST, "User assignee tidak ditemukan."));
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

  private ContractBalance requireBalance(Long loanContractId) {
    return balanceRepository
        .findById(loanContractId)
        .orElseThrow(
            () -> new ApiException(HttpStatus.CONFLICT, "Saldo kontrak tidak ditemukan."));
  }

  private LocalDate systemDate() {
    return systemDateService.current();
  }

  private TellerReversalResponse toResponse(TellerReversal rev) {
    return new TellerReversalResponse(
        rev.getId(),
        rev.getTxnCode(),
        rev.getKodeTransaksi(),
        rev.getSourceTxnCode(),
        rev.getSourceTable(),
        rev.getSourceId(),
        rev.getSourceKodeTransaksi(),
        rev.getLoanContractId(),
        rev.getNominal(),
        rev.getAlasan(),
        rev.getStatus(),
        rev.getCoaDebitId(),
        rev.getCoaCreditId(),
        rev.getOtorisasiRequestId(),
        rev.getCreatedAt());
  }

  private OtorisasiRequestResponse toRequestResponse(OtorisasiRequest req) {
    return new OtorisasiRequestResponse(
        req.getId(),
        req.getJenis(),
        req.getStatus(),
        req.getJalur(),
        req.getLoanContractId(),
        req.getUserPengajuId(),
        req.getAssigneeUserId(),
        req.getKeterangan(),
        req.getCreatedAt(),
        req.getDecidedAt());
  }

  /** Internal resolved source transaction. */
  private record SourceCtx(
      String sourceTable,
      Long sourceId,
      String txnCode,
      String kodeTransaksi,
      Long userTellerId,
      String status,
      LocalDate tanggal,
      BigDecimal nominal,
      String keterangan,
      String channelOrMetode,
      String norek,
      String norekSumber,
      String norekTujuan,
      Long coaDebitId,
      Long coaCreditId,
      Long loanContractId,
      Instant createdAt,
      boolean eligible,
      String ineligibleReason) {

    SourceCtx withEligible() {
      return new SourceCtx(
          sourceTable,
          sourceId,
          txnCode,
          kodeTransaksi,
          userTellerId,
          status,
          tanggal,
          nominal,
          keterangan,
          channelOrMetode,
          norek,
          norekSumber,
          norekTujuan,
          coaDebitId,
          coaCreditId,
          loanContractId,
          createdAt,
          true,
          null);
    }

    SourceCtx withIneligible(String reason) {
      return new SourceCtx(
          sourceTable,
          sourceId,
          txnCode,
          kodeTransaksi,
          userTellerId,
          status,
          tanggal,
          nominal,
          keterangan,
          channelOrMetode,
          norek,
          norekSumber,
          norekTujuan,
          coaDebitId,
          coaCreditId,
          loanContractId,
          createdAt,
          false,
          reason);
    }

    static SourceCtx fromDeposit(TellerDeposit d) {
      return new SourceCtx(
          TellerReversal.SRC_DEPOSIT,
          d.getId(),
          d.getTxnCode(),
          d.getKodeTransaksi(),
          d.getUserTellerId(),
          d.getStatus(),
          d.getTanggalSetor(),
          d.getNominal(),
          d.getKeterangan(),
          d.getMetode(),
          d.getNomorRekeningKredit(),
          null,
          null,
          d.getCoaDebitId(),
          d.getCoaCreditId(),
          d.getLoanContractId(),
          d.getCreatedAt(),
          false,
          null);
    }

    static SourceCtx fromWithdrawal(TellerWithdrawal w) {
      return new SourceCtx(
          TellerReversal.SRC_WITHDRAWAL,
          w.getId(),
          w.getTxnCode(),
          w.getKodeTransaksi(),
          w.getUserTellerId(),
          w.getStatus(),
          w.getTanggalTarik(),
          w.getNominal(),
          w.getKeterangan(),
          w.getMetode(),
          w.getNomorRekeningKredit(),
          null,
          null,
          w.getCoaDebitId(),
          w.getCoaCreditId(),
          w.getLoanContractId(),
          w.getCreatedAt(),
          false,
          null);
    }

    static SourceCtx fromTransfer(TellerTransfer t) {
      Long coa = t.getCoaTitipanId();
      return new SourceCtx(
          TellerReversal.SRC_TRANSFER,
          t.getId(),
          t.getTxnCode(),
          t.getKodeTransaksi(),
          t.getUserTellerId(),
          t.getStatus(),
          t.getTanggalTransfer(),
          t.getNominal(),
          t.getKeterangan(),
          TellerTxnCodes.PEMINDAHBUKUAN,
          null,
          t.getNomorRekeningSumber(),
          t.getNomorRekeningTujuan(),
          coa,
          coa,
          t.getLoanContractIdSumber(),
          t.getCreatedAt(),
          false,
          null);
    }

    static SourceCtx fromIncome(TellerIncome i) {
      return new SourceCtx(
          TellerReversal.SRC_INCOME,
          i.getId(),
          i.getTxnCode(),
          i.getKodeTransaksi(),
          i.getUserTellerId(),
          i.getStatus(),
          i.getTanggalTransaksi(),
          i.getNominal(),
          i.getKeterangan(),
          i.getChannel(),
          i.getNomorRekeningKredit(),
          null,
          null,
          i.getCoaDebitId(),
          i.getCoaCreditId(),
          i.getLoanContractId(),
          i.getCreatedAt(),
          false,
          null);
    }

    static SourceCtx fromExpense(TellerExpense e) {
      return new SourceCtx(
          TellerReversal.SRC_EXPENSE,
          e.getId(),
          e.getTxnCode(),
          e.getKodeTransaksi(),
          e.getUserTellerId(),
          e.getStatus(),
          e.getTanggalTransaksi(),
          e.getNominal(),
          e.getKeterangan(),
          e.getChannel(),
          e.getNomorRekeningKredit(),
          null,
          null,
          e.getCoaDebitId(),
          e.getCoaCreditId(),
          e.getLoanContractId(),
          e.getCreatedAt(),
          false,
          null);
    }

    static SourceCtx fromKas(TellerKasKasanah k) {
      return new SourceCtx(
          TellerReversal.SRC_KAS_KASANAH,
          k.getId(),
          k.getTxnCode(),
          k.getKodeTransaksi(),
          k.getUserTellerId(),
          k.getStatus(),
          k.getTanggalTransaksi(),
          k.getNominal(),
          k.getKeterangan(),
          k.getJenis(),
          null,
          null,
          null,
          k.getCoaDebitId(),
          k.getCoaCreditId(),
          null,
          k.getCreatedAt(),
          false,
          null);
    }
  }
}
