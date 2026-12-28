package com.motokredit.transaksi.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalPreviewHelper;
import com.motokredit.accounting.service.JurnalService;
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
import com.motokredit.transaksi.domain.TransaksiEarlyPayoff;
import com.motokredit.transaksi.domain.TransaksiExpense;
import com.motokredit.transaksi.domain.TransaksiIncome;
import com.motokredit.transaksi.domain.TransaksiKasKasanah;
import com.motokredit.transaksi.domain.TransaksiLedgerLokal;
import com.motokredit.transaksi.domain.TransaksiLedgerLokalLine;
import com.motokredit.transaksi.domain.TransaksiReversal;
import com.motokredit.transaksi.domain.TransaksiTransfer;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.domain.TransaksiWithdrawal;
import com.motokredit.transaksi.repo.TransaksiDepositRepository;
import com.motokredit.transaksi.repo.TransaksiEarlyPayoffRepository;
import com.motokredit.transaksi.repo.TransaksiExpenseRepository;
import com.motokredit.transaksi.repo.TransaksiIncomeRepository;
import com.motokredit.transaksi.repo.TransaksiKasKasanahRepository;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalLineRepository;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalRepository;
import com.motokredit.transaksi.repo.TransaksiReversalRepository;
import com.motokredit.transaksi.repo.TransaksiTransferRepository;
import com.motokredit.transaksi.repo.TransaksiWithdrawalRepository;
import com.motokredit.transaksi.web.dto.CreateTransaksiReversalRequest;
import com.motokredit.transaksi.web.dto.TransaksiReversalKandidatResponse;
import com.motokredit.transaksi.web.dto.TransaksiReversalKomplemenResponse;
import com.motokredit.transaksi.web.dto.TransaksiReversalLookupJournalResponse;
import com.motokredit.transaksi.web.dto.TransaksiReversalLookupLineResponse;
import com.motokredit.transaksi.web.dto.TransaksiReversalLookupResponse;
import com.motokredit.transaksi.web.dto.TransaksiReversalMutationResponse;
import com.motokredit.transaksi.web.dto.TransaksiReversalResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import com.motokredit.auth.password.PasswordAuthGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Unified reversal by kode transaksi (XX…ZZ). Bukti di {@code transaksi_reversals} (txn_code=14).
 * Overlimit → OTOR_REVERSAL. Reversal tidak bisa di-reversal.
 */
@Service
public class TransaksiReversalService {

  private static final Set<String> BLOCKING_REV_STATUS =
      Set.of(TransaksiReversal.STATUS_MENUNGGU_OTOR, TransaksiReversal.STATUS_POSTED);

  private final TransaksiDepositRepository depositRepository;
  private final TransaksiWithdrawalRepository withdrawalRepository;
  private final TransaksiTransferRepository transferRepository;
  private final TransaksiIncomeRepository incomeRepository;
  private final TransaksiExpenseRepository expenseRepository;
  private final TransaksiKasKasanahRepository kasKasanahRepository;
  private final TransaksiKasKasanahService kasKasanahService;
  private final TransaksiLedgerLokalRepository ledgerLokalRepository;
  private final TransaksiLedgerLokalLineRepository ledgerLokalLineRepository;
  private final TransaksiLedgerLokalReversalKomplemenService ledgerKomplemenService;
  private final TransaksiReversalTurunanService turunanService;
  private final TransaksiEarlyPayoffRepository earlyPayoffRepository;
  private final TransaksiPelunasanReversalKomplemenService pelunasanKomplemenService;
  private final TransaksiDroppingReversalKomplemenService droppingKomplemenService;
  private final TransaksiPersediaanReversalKomplemenService persediaanKomplemenService;
  private final TransaksiInventarisBddReversalKomplemenService inventarisBddKomplemenService;
  private final TransaksiReversalRepository reversalRepository;
  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final DebiturRepository debiturRepository;
  private final HakLimitService hakLimitService;
  private final OtorisasiKandidatService kandidatService;
  private final OtorisasiRequestRepository requestRepository;
  private final OtorisasiSnapshotRepository snapshotRepository;
  private final UserAccountRepository userAccountRepository;
  private final PasswordAuthGuard passwordAuthGuard;
  private final ObjectMapper objectMapper;
  private final SystemDateService systemDateService;
  private final CabangTrxJurnalService cabangTrxJurnalService;
  private final JournalEntryRepository journalEntryRepository;
  private final JournalLineRepository journalLineRepository;
  private final JurnalPreviewHelper jurnalPreviewHelper;
  private final OtorisasiAuthorizedByResolver authorizedByResolver;
  private final PrintValidasiService printValidasiService;

  public TransaksiReversalService(
      TransaksiDepositRepository depositRepository,
      TransaksiWithdrawalRepository withdrawalRepository,
      TransaksiTransferRepository transferRepository,
      TransaksiIncomeRepository incomeRepository,
      TransaksiExpenseRepository expenseRepository,
      TransaksiKasKasanahRepository kasKasanahRepository,
      TransaksiKasKasanahService kasKasanahService,
      TransaksiLedgerLokalRepository ledgerLokalRepository,
      TransaksiLedgerLokalLineRepository ledgerLokalLineRepository,
      TransaksiLedgerLokalReversalKomplemenService ledgerKomplemenService,
      TransaksiReversalTurunanService turunanService,
      TransaksiEarlyPayoffRepository earlyPayoffRepository,
      TransaksiPelunasanReversalKomplemenService pelunasanKomplemenService,
      TransaksiDroppingReversalKomplemenService droppingKomplemenService,
      TransaksiPersediaanReversalKomplemenService persediaanKomplemenService,
      TransaksiInventarisBddReversalKomplemenService inventarisBddKomplemenService,
      TransaksiReversalRepository reversalRepository,
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      DebiturRepository debiturRepository,
      HakLimitService hakLimitService,
      OtorisasiKandidatService kandidatService,
      OtorisasiRequestRepository requestRepository,
      OtorisasiSnapshotRepository snapshotRepository,
      UserAccountRepository userAccountRepository,
      PasswordAuthGuard passwordAuthGuard,
      ObjectMapper objectMapper,
      SystemDateService systemDateService,
      CabangTrxJurnalService cabangTrxJurnalService,
      JournalEntryRepository journalEntryRepository,
      JournalLineRepository journalLineRepository,
      JurnalPreviewHelper jurnalPreviewHelper,
      OtorisasiAuthorizedByResolver authorizedByResolver,
      PrintValidasiService printValidasiService) {
    this.depositRepository = depositRepository;
    this.withdrawalRepository = withdrawalRepository;
    this.transferRepository = transferRepository;
    this.incomeRepository = incomeRepository;
    this.expenseRepository = expenseRepository;
    this.kasKasanahRepository = kasKasanahRepository;
    this.kasKasanahService = kasKasanahService;
    this.ledgerLokalRepository = ledgerLokalRepository;
    this.ledgerLokalLineRepository = ledgerLokalLineRepository;
    this.ledgerKomplemenService = ledgerKomplemenService;
    this.turunanService = turunanService;
    this.earlyPayoffRepository = earlyPayoffRepository;
    this.pelunasanKomplemenService = pelunasanKomplemenService;
    this.droppingKomplemenService = droppingKomplemenService;
    this.persediaanKomplemenService = persediaanKomplemenService;
    this.inventarisBddKomplemenService = inventarisBddKomplemenService;
    this.reversalRepository = reversalRepository;
    this.loanContractRepository = loanContractRepository;
    this.balanceRepository = balanceRepository;
    this.debiturRepository = debiturRepository;
    this.hakLimitService = hakLimitService;
    this.kandidatService = kandidatService;
    this.requestRepository = requestRepository;
    this.snapshotRepository = snapshotRepository;
    this.userAccountRepository = userAccountRepository;
    this.passwordAuthGuard = passwordAuthGuard;
    this.objectMapper = objectMapper;
    this.systemDateService = systemDateService;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
    this.journalEntryRepository = journalEntryRepository;
    this.journalLineRepository = journalLineRepository;
    this.jurnalPreviewHelper = jurnalPreviewHelper;
    this.authorizedByResolver = authorizedByResolver;
    this.printValidasiService = printValidasiService;
  }

  @Transactional(readOnly = true)
  public TransaksiReversalLookupResponse lookup(UserAccount teller, String kodeRaw) {
    SourceCtx src = resolveSource(kodeRaw, teller.getId(), false);
    return toLookup(src);
  }

  /**
   * Lookup jenis non-teller. Phase R4: {@code PELUNASAN_DIPERCEPAT} + id pelunasan atau nomor
   * rekening. Phase R5: {@code DROPPING} + nomor kontrak atau nomor rekening. Lookup kode 16 digit
   * teller tidak berubah.
   */
  @Transactional(readOnly = true)
  public TransaksiReversalLookupResponse lookupJenis(
      UserAccount teller, String jenisRaw, String identifierRaw) {
    SourceCtx src = resolveJenis(jenisRaw, identifierRaw, teller.getId(), false, null);
    return toLookup(src);
  }

  /**
   * Daftar posting hari ini milik user untuk jenis + identifier. Tidak memilih yang pertama jika
   * hasil lebih dari satu.
   */
  @Transactional(readOnly = true)
  public List<TransaksiReversalKandidatResponse> listKandidatJenis(
      UserAccount teller, String jenisRaw, String identifierRaw) {
    if (jenisRaw == null || jenisRaw.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Jenis transaksi wajib diisi.");
    }
    if (identifierRaw == null || identifierRaw.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Identifier wajib diisi.");
    }
    String jenis = jenisRaw.trim().toUpperCase(Locale.ROOT);
    Long loginUserId = teller.getId();
    LocalDate hariIni = systemDate();
    if (TransaksiReversal.JENIS_PELUNASAN_DIPERCEPAT.equals(jenis)) {
      return listKandidatPelunasan(identifierRaw.trim(), loginUserId, hariIni);
    }
    if (TransaksiReversal.JENIS_DROPPING.equals(jenis)) {
      return listKandidatDropping(identifierRaw.trim(), loginUserId, hariIni);
    }
    if (TransaksiPersediaanReversalKomplemenService.isPersediaanJenis(jenis)) {
      return persediaanKomplemenService.listKandidat(jenis, identifierRaw, loginUserId);
    }
    if (TransaksiInventarisBddReversalKomplemenService.isAmorJenis(jenis)) {
      List<TransaksiReversalKandidatResponse> rows =
          inventarisBddKomplemenService.listKandidat(jenis, identifierRaw, loginUserId);
      List<TransaksiReversalKandidatResponse> filtered = new ArrayList<>();
      for (TransaksiReversalKandidatResponse row : rows) {
        if (row.tanggal() != null && hariIni.equals(row.tanggal())) {
          filtered.add(row);
        }
      }
      return filtered;
    }
    throw new ApiException(
        HttpStatus.BAD_REQUEST, "Jenis transaksi tidak dapat di-reversal: " + jenisRaw.trim());
  }

  @Transactional
  public TransaksiReversalMutationResponse create(
      UserAccount pengaju, CreateTransaksiReversalRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode transaksi wajib diisi.");
    }
    String alasan = request.alasan() == null ? "" : request.alasan().trim();
    if (alasan.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Alasan reversal wajib diisi.");
    }

    SourceCtx src = resolveCreate(request, pengaju.getId());

    if (!needsOtorisasi(pengaju.getId(), src.nominal())) {
      TransaksiReversalResponse body = applyPosted(src, pengaju.getId(), alasan, null, null);
      return TransaksiReversalMutationResponse.posted(
          "Reversal berhasil. Efek transaksi sumber dibatalkan.", body, resolvePrintValidasi(body));
    }

    if (request.assigneeUserId() == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nominal melebihi limit reversal. Pilih tukang otor.");
    }

    UserAccount assignee = requireKandidatAssignee(request.assigneeUserId(), src.nominal());
    String jalur = normalizeJalur(request.jalur());

    if (OtorisasiJalur.REMOTE.equals(jalur)) {
      TransaksiReversal pending = newPending(src, pengaju.getId(), alasan);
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
      return TransaksiReversalMutationResponse.menunggu(
          "Permintaan otorisasi reversal berhasil dikirim. Efek belum diterapkan.",
          toResponse(pending),
          toRequestResponse(saved));
    }

    verifyAssigneePassword(assignee, request.password());
    Instant now = Instant.now();
    TransaksiReversal pending = newPending(src, pengaju.getId(), alasan);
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

    TransaksiReversalResponse body =
        applyPosted(src, pengaju.getId(), alasan, saved.getId(), pending);
    return TransaksiReversalMutationResponse.posted(
        "Otorisasi langsung berhasil (Setuju). Reversal POSTED.", body, resolvePrintValidasi(body));
  }

  @Transactional
  public TransaksiReversalResponse applyOtorSetuju(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_REVERSAL.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan OTOR_REVERSAL.");
    }
    TransaksiReversal pending =
        reversalRepository
            .findByOtorisasiRequestId(req.getId())
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.CONFLICT,
                        "Bukti reversal tidak ditemukan untuk request otorisasi ini."));
    if (!TransaksiReversal.STATUS_MENUNGGU_OTOR.equals(pending.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Reversal sudah diproses (status: " + pending.getStatus() + ").");
    }

    // Abaikan pending ini sendiri saat cek blocking — jika tidak, MENUNGGU_OTOR
    // milik request yang sedang di-Setuju akan menolak dirinya sendiri (jalur REMOTE).
    SourceCtx src = resolvePending(pending, true);
    return applyPosted(
        src, pending.getUserPengajuId(), pending.getAlasan(), req.getId(), pending);
  }

  /**
   * Dry-run jurnal reversal (mirror Dr/Cr sumber, atau flip multi-line Ledger) — tanpa efek
   * saldo / POST / GL.
   */
  @Transactional(readOnly = true)
  public List<JurnalPreviewHelper.PreviewLine> previewJurnalFromOtor(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_REVERSAL.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan OTOR_REVERSAL.");
    }
    TransaksiReversal pending =
        reversalRepository
            .findByOtorisasiRequestId(req.getId())
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.CONFLICT,
                        "Bukti reversal tidak ditemukan untuk request otorisasi ini."));
    if (!TransaksiReversal.STATUS_MENUNGGU_OTOR.equals(pending.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Reversal sudah diproses (status: " + pending.getStatus() + ").");
    }
    SourceCtx src = resolvePending(pending, true);
    String alasan = pending.getAlasan();
    String ketSistem = keteranganSistemReversal(src);
    List<JurnalService.MultiLineSpec> original = loadOriginalJournalLines(src);
    List<JurnalService.MultiLineSpec> mirror =
        cabangTrxJurnalService.buildReversalMirrorLines(original, ketSistem, alasan);
    return new ArrayList<>(
        jurnalPreviewHelper.fromMulti(
            mirror, JournalEventTypes.TRANSAKSI_REVERSAL, "REVERSAL"));
  }

  @Transactional
  public void applyOtorTolak(OtorisasiRequest req) {
    updatePendingStatus(req, TransaksiReversal.STATUS_DITOLAK);
  }

  @Transactional
  public void applyOtorRevisi(OtorisasiRequest req) {
    updatePendingStatus(req, TransaksiReversal.STATUS_REVISI);
  }

  @Transactional
  public void applyOtorCabut(OtorisasiRequest req) {
    updatePendingStatus(req, TransaksiReversal.STATUS_DIBATALKAN);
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
              if (TransaksiReversal.STATUS_MENUNGGU_OTOR.equals(rev.getStatus())) {
                rev.setStatus(newStatus);
                rev.touchUpdatedAt();
                reversalRepository.save(rev);
              }
            });
  }

  private TransaksiReversalResponse applyPosted(
      SourceCtx src,
      Long pengajuId,
      String alasan,
      Long otorisasiRequestId,
      TransaksiReversal existingPending) {
    // Ambil jurnal sumber sebelum undo: undo penyelesaian inventaris melepas tautan ke jurnalnya.
    List<JurnalService.MultiLineSpec> original = loadOriginalJournalLines(src);
    List<Long> coaTutupDemand = applySourceEffects(src, pengajuId);

    boolean multiJournal =
        TransaksiReversal.SRC_LEDGER_LOKAL.equals(src.sourceTable())
            || TransaksiReversal.SRC_EARLY_PAYOFF.equals(src.sourceTable())
            || TransaksiReversal.SRC_LOAN_ACTIVATION.equals(src.sourceTable())
            || TransaksiPersediaanReversalKomplemenService.isPersediaanSource(src.sourceTable())
            || TransaksiInventarisBddReversalKomplemenService.isAmorSource(src.sourceTable());
    Long mirrorDebit = multiJournal ? null : src.coaCreditId();
    Long mirrorCredit = multiJournal ? null : src.coaDebitId();

    TransaksiReversal rev;
    if (existingPending != null) {
      rev = existingPending;
      rev.setStatus(TransaksiReversal.STATUS_POSTED);
      rev.setCoaDebitId(mirrorDebit);
      rev.setCoaCreditId(mirrorCredit);
      if (otorisasiRequestId != null) {
        rev.setOtorisasiRequestId(otorisasiRequestId);
      }
      rev.touchUpdatedAt();
    } else {
      rev = new TransaksiReversal();
      rev.setTxnCode(TransaksiTxnCodes.REVERSAL);
      rev.setSourceTxnCode(src.txnCode());
      rev.setSourceTable(src.sourceTable());
      rev.setSourceId(src.sourceId());
      rev.setSourceKodeTransaksi(src.kodeTransaksi());
      rev.setUserPengajuId(pengajuId);
      rev.setLoanContractId(src.loanContractId());
      rev.setNominal(src.nominal());
      rev.setAlasan(alasan);
      rev.setStatus(TransaksiReversal.STATUS_POSTED);
      rev.setCoaDebitId(mirrorDebit);
      rev.setCoaCreditId(mirrorCredit);
      rev.setOtorisasiRequestId(otorisasiRequestId);
    }

    // Assign kode setelah id ada
    if (rev.getKodeTransaksi() == null || rev.getKodeTransaksi().isBlank()) {
      rev.setKodeTransaksi(null);
    }
    TransaksiReversal saved = reversalRepository.save(rev);
    if (saved.getKodeTransaksi() == null || saved.getKodeTransaksi().isBlank()) {
      String kode =
          TransaksiTxnKodeHelper.assignUnique(
              TransaksiTxnCodes.REVERSAL,
              saved.getCreatedAt(),
              saved.getId(),
              reversalRepository::existsByKodeTransaksi);
      saved.setKodeTransaksi(kode);
      saved = reversalRepository.save(saved);
    }

    String ketSistem = keteranganSistemReversal(src);
    cabangTrxJurnalService.postReversalMirror(
        systemDate(),
        JournalEventTypes.TRANSAKSI_REVERSAL,
        ketSistem,
        alasan,
        original,
        JournalEventTypes.SRC_TRANSAKSI_REVERSAL,
        saved.getId(),
        src.loanContractId(),
        pengajuId,
        authorizedByResolver.resolveAuthorizedByUserId(otorisasiRequestId));

    if (TransaksiReversal.SRC_LEDGER_LOKAL.equals(src.sourceTable())) {
      ledgerKomplemenService.syncNominalSetelahJurnal(coaTutupDemand);
    }

    return toResponse(saved);
  }

  /**
   * Semua baris jurnal posted transaksi sumber (semua {@code journal_entries} + RAK & tag cabang),
   * urutan jurnal id lalu {@code line_no}.
   */
  private List<JurnalService.MultiLineSpec> loadOriginalJournalLines(SourceCtx src) {
    List<JournalEntry> entries = loadJournalsForSource(src);
    if (entries.isEmpty()) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Jurnal transaksi sumber tidak ditemukan; tidak bisa mirror reversal.");
    }
    List<JurnalService.MultiLineSpec> specs = new ArrayList<>();
    for (JournalEntry entry : entries) {
      List<JournalLine> lines =
          journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(entry.getId());
      if (lines.isEmpty()) {
        throw new ApiException(
            HttpStatus.CONFLICT, "Baris jurnal sumber kosong; tidak bisa mirror reversal.");
      }
      for (JournalLine line : lines) {
        specs.add(
            new JurnalService.MultiLineSpec(
                line.getCoaId(),
                line.getSide(),
                line.getNominal(),
                line.getKeteranganSistem(),
                line.getKeteranganUser(),
                line.getKodeCabang()));
      }
    }
    if (specs.isEmpty()) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Baris jurnal sumber kosong; tidak bisa mirror reversal.");
    }
    return specs;
  }

  private List<JournalEntry> loadSourceJournals(String sourceType, Long sourceId) {
    if (sourceType == null || sourceId == null) {
      return List.of();
    }
    return journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(sourceType, sourceId);
  }

  private List<JournalEntry> loadJournalsForSource(SourceCtx src) {
    if (src == null) {
      return List.of();
    }
    if (TransaksiReversal.SRC_EARLY_PAYOFF.equals(src.sourceTable())) {
      TransaksiEarlyPayoff payoff =
          earlyPayoffRepository.findById(src.sourceId()).orElse(null);
      return pelunasanKomplemenService.loadPayoffJournals(payoff);
    }
    if (TransaksiReversal.SRC_LOAN_ACTIVATION.equals(src.sourceTable())) {
      return droppingKomplemenService.loadActivationJournals(src.sourceId());
    }
    if (TransaksiPersediaanReversalKomplemenService.isPersediaanSource(src.sourceTable())) {
      return persediaanKomplemenService.loadJournals(src.sourceTable(), src.sourceId());
    }
    if (TransaksiInventarisBddReversalKomplemenService.isAmorSource(src.sourceTable())) {
      return inventarisBddKomplemenService.loadJournals(src.sourceTable(), src.sourceId());
    }
    return loadSourceJournals(src.sourceTable(), src.sourceId());
  }

  private static String flipSide(String side) {
    if (TransaksiLedgerLokalLine.SIDE_DEBET.equals(side)) {
      return TransaksiLedgerLokalLine.SIDE_KREDIT;
    }
    if (TransaksiLedgerLokalLine.SIDE_KREDIT.equals(side)) {
      return TransaksiLedgerLokalLine.SIDE_DEBET;
    }
    throw new ApiException(HttpStatus.CONFLICT, "Sisi baris sumber tidak valid: " + side);
  }

  private List<Long> applySourceEffects(SourceCtx src, Long actorUserId) {
    List<Long> coaTutupDemand = List.of();
    switch (src.sourceTable()) {
      case TransaksiReversal.SRC_DEPOSIT -> {
        TransaksiDeposit d =
            depositRepository
                .findById(src.sourceId())
                .orElseThrow(
                    () -> new ApiException(HttpStatus.CONFLICT, "Setoran sumber tidak ditemukan."));
        ContractBalance bal = requireBalance(d.getLoanContractId());
        bal.setSaldoTitipan(bal.getSaldoTitipan().subtract(d.getNominal()));
        bal.touchUpdatedAt();
        balanceRepository.save(bal);
        d.setStatus(TransaksiDeposit.STATUS_REVERSED);
        d.touchUpdatedAt();
        depositRepository.save(d);
      }
      case TransaksiReversal.SRC_WITHDRAWAL -> {
        TransaksiWithdrawal w =
            withdrawalRepository
                .findById(src.sourceId())
                .orElseThrow(
                    () ->
                        new ApiException(HttpStatus.CONFLICT, "Penarikan sumber tidak ditemukan."));
        ContractBalance bal = requireBalance(w.getLoanContractId());
        bal.setSaldoTitipan(bal.getSaldoTitipan().add(w.getNominal()));
        bal.touchUpdatedAt();
        balanceRepository.save(bal);
        w.setStatus(TransaksiWithdrawal.STATUS_REVERSED);
        w.touchUpdatedAt();
        withdrawalRepository.save(w);
      }
      case TransaksiReversal.SRC_TRANSFER -> {
        TransaksiTransfer t =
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
        t.setStatus(TransaksiTransfer.STATUS_REVERSED);
        t.touchUpdatedAt();
        transferRepository.save(t);
      }
      case TransaksiReversal.SRC_INCOME -> {
        TransaksiIncome row =
            incomeRepository
                .findById(src.sourceId())
                .orElseThrow(
                    () ->
                        new ApiException(
                            HttpStatus.CONFLICT, "Pendapatan sumber tidak ditemukan."));
        if (TransaksiIncome.CHANNEL_TITIPAN.equals(row.getChannel()) && row.getLoanContractId() != null) {
          ContractBalance bal = requireBalance(row.getLoanContractId());
          bal.setSaldoTitipan(bal.getSaldoTitipan().add(row.getNominal()));
          bal.touchUpdatedAt();
          balanceRepository.save(bal);
        }
        row.setStatus(TransaksiIncome.STATUS_REVERSED);
        row.touchUpdatedAt();
        incomeRepository.save(row);
      }
      case TransaksiReversal.SRC_EXPENSE -> {
        TransaksiExpense row =
            expenseRepository
                .findById(src.sourceId())
                .orElseThrow(
                    () -> new ApiException(HttpStatus.CONFLICT, "Biaya sumber tidak ditemukan."));
        if (TransaksiExpense.CHANNEL_TITIPAN.equals(row.getChannel())
            && row.getLoanContractId() != null) {
          ContractBalance bal = requireBalance(row.getLoanContractId());
          bal.setSaldoTitipan(bal.getSaldoTitipan().add(row.getNominal()));
          bal.touchUpdatedAt();
          balanceRepository.save(bal);
        }
        row.setStatus(TransaksiExpense.STATUS_REVERSED);
        row.touchUpdatedAt();
        expenseRepository.save(row);
      }
      case TransaksiReversal.SRC_KAS_KASANAH -> {
        TransaksiKasKasanah row =
            kasKasanahRepository
                .findById(src.sourceId())
                .orElseThrow(
                    () ->
                        new ApiException(
                            HttpStatus.CONFLICT, "Kas Kasanah sumber tidak ditemukan."));
        // Mirror pecahan sebelum status REVERSED; gagal → seluruh reverse di-rollback.
        kasKasanahService.applyReversalDenominasi(row);
        row.setStatus(TransaksiKasKasanah.STATUS_REVERSED);
        row.touchUpdatedAt();
        kasKasanahRepository.save(row);
      }
      case TransaksiReversal.SRC_LEDGER_LOKAL -> {
        TransaksiLedgerLokal row =
            ledgerLokalRepository
                .findById(src.sourceId())
                .orElseThrow(
                    () ->
                        new ApiException(
                            HttpStatus.CONFLICT, "Ledger Lokal sumber tidak ditemukan."));
        // Undo komplemen dulu; gagal → reverse utuh rollback, jurnal lawan belum ditulis.
        coaTutupDemand = ledgerKomplemenService.undo(row, actorUserId);
        row.setStatus(TransaksiLedgerLokal.STATUS_REVERSED);
        row.touchUpdatedAt();
        ledgerLokalRepository.save(row);
      }
      case TransaksiReversal.SRC_EARLY_PAYOFF -> {
        TransaksiEarlyPayoff row =
            earlyPayoffRepository
                .findById(src.sourceId())
                .orElseThrow(
                    () ->
                        new ApiException(
                            HttpStatus.CONFLICT, "Pelunasan sumber tidak ditemukan."));
        pelunasanKomplemenService.undo(row);
        row.setStatus(TransaksiEarlyPayoff.STATUS_REVERSED);
        row.touchUpdatedAt();
        earlyPayoffRepository.save(row);
      }
      case TransaksiReversal.SRC_LOAN_ACTIVATION -> {
        droppingKomplemenService.undo(src.sourceId());
      }
      case TransaksiReversal.SRC_TRANSAKSI_PERSEDIAAN,
          TransaksiReversal.SRC_PERSEDIAAN_ADJUST,
          TransaksiReversal.SRC_PERSEDIAAN_CONVERT,
          TransaksiReversal.SRC_PERSEDIAAN_MUTASI ->
          persediaanKomplemenService.undo(src.sourceTable(), src.sourceId());
      case TransaksiReversal.SRC_TRANSAKSI_INVENTARIS,
          TransaksiReversal.SRC_INVENTARIS_SETTLE,
          TransaksiReversal.SRC_TRANSAKSI_BDD ->
          inventarisBddKomplemenService.undo(src.sourceTable(), src.sourceId());
      default ->
          throw new ApiException(
              HttpStatus.CONFLICT, "Jenis sumber reversal tidak dikenali: " + src.sourceTable());
    }
    return coaTutupDemand;
  }

  private TransaksiReversal newPending(SourceCtx src, Long pengajuId, String alasan) {
    TransaksiReversal rev = new TransaksiReversal();
    rev.setTxnCode(TransaksiTxnCodes.REVERSAL);
    rev.setKodeTransaksi(null);
    rev.setSourceTxnCode(src.txnCode());
    rev.setSourceTable(src.sourceTable());
    rev.setSourceId(src.sourceId());
    rev.setSourceKodeTransaksi(src.kodeTransaksi());
    rev.setUserPengajuId(pengajuId);
    rev.setLoanContractId(src.loanContractId());
    rev.setNominal(src.nominal());
    rev.setAlasan(alasan);
    rev.setStatus(TransaksiReversal.STATUS_MENUNGGU_OTOR);
    TransaksiReversal saved = reversalRepository.save(rev);
    String kode =
        TransaksiTxnKodeHelper.assignUnique(
            TransaksiTxnCodes.REVERSAL,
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
    return resolveSource(kodeRaw, loginUserId, requireEligible, null);
  }

  /**
   * @param ignoreReversalId jika non-null, abaikan id ini saat cek blocking (pending otor yang
   *     sedang di-Setuju)
   */
  private SourceCtx resolveCreate(CreateTransaksiReversalRequest request, Long loginUserId) {
    if (request.jenis() != null && !request.jenis().isBlank()) {
      return resolveJenis(request.jenis(), request.identifier(), loginUserId, true, null);
    }
    if (request.kode() == null || request.kode().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode transaksi wajib diisi.");
    }
    return resolveSource(request.kode(), loginUserId, true);
  }

  private SourceCtx resolvePending(TransaksiReversal pending, boolean requireEligible) {
    if (pending != null && TransaksiReversal.SRC_EARLY_PAYOFF.equals(pending.getSourceTable())) {
      return resolvePelunasanById(
          pending.getSourceId(), pending.getUserPengajuId(), requireEligible, pending.getId());
    }
    if (pending != null && TransaksiReversal.SRC_LOAN_ACTIVATION.equals(pending.getSourceTable())) {
      return resolveDroppingById(
          pending.getSourceId(),
          pending.getSourceKodeTransaksi(),
          pending.getUserPengajuId(),
          requireEligible,
          pending.getId());
    }
    if (pending != null
        && TransaksiPersediaanReversalKomplemenService.isPersediaanSource(pending.getSourceTable())) {
      return applyGates(
          SourceCtx.fromPersediaan(
              persediaanKomplemenService.resolveBySource(
                  pending.getSourceTable(), pending.getSourceId())),
          pending.getUserPengajuId(),
          requireEligible,
          pending.getId());
    }
    if (pending != null
        && TransaksiInventarisBddReversalKomplemenService.isAmorSource(pending.getSourceTable())) {
      return applyGates(
          SourceCtx.fromAmor(
              inventarisBddKomplemenService.resolveBySource(
                  pending.getSourceTable(), pending.getSourceId())),
          pending.getUserPengajuId(),
          requireEligible,
          pending.getId());
    }
    return resolveSource(
        pending.getSourceKodeTransaksi(), pending.getUserPengajuId(), requireEligible, pending.getId());
  }

  private SourceCtx resolveJenis(
      String jenisRaw,
      String identifierRaw,
      Long loginUserId,
      boolean requireEligible,
      Long ignoreReversalId) {
    if (jenisRaw == null || jenisRaw.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Jenis transaksi wajib diisi.");
    }
    String jenis = jenisRaw.trim().toUpperCase(Locale.ROOT);
    if (TransaksiReversal.JENIS_PELUNASAN_DIPERCEPAT.equals(jenis)) {
      return resolvePelunasanIdentifier(identifierRaw, loginUserId, requireEligible, ignoreReversalId);
    }
    if (TransaksiReversal.JENIS_DROPPING.equals(jenis)) {
      return resolveDroppingIdentifier(identifierRaw, loginUserId, requireEligible, ignoreReversalId);
    }
    if (TransaksiPersediaanReversalKomplemenService.isPersediaanJenis(jenis)) {
      return applyGates(
          SourceCtx.fromPersediaan(persediaanKomplemenService.resolveJenis(jenis, identifierRaw)),
          loginUserId,
          requireEligible,
          ignoreReversalId);
    }
    if (TransaksiInventarisBddReversalKomplemenService.isAmorJenis(jenis)) {
      return applyGates(
          SourceCtx.fromAmor(inventarisBddKomplemenService.resolveJenis(jenis, identifierRaw)),
          loginUserId,
          requireEligible,
          ignoreReversalId);
    }
    throw new ApiException(
        HttpStatus.BAD_REQUEST, "Jenis transaksi tidak dapat di-reversal: " + jenisRaw.trim());
  }

  private SourceCtx resolveSource(
      String kodeRaw, Long loginUserId, boolean requireEligible, Long ignoreReversalId) {
    if (kodeRaw == null || kodeRaw.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode transaksi wajib diisi.");
    }
    String trimmed = kodeRaw.trim();
    if (tampakIdentifierInventarisAtauBdd(trimmed)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Halaman ini hanya lookup kode transaksi 16 digit. Identifier Inventaris/BDD memakai jenis + identifier dan belum tersedia di lookup kode.");
    }
    if (!trimmed.matches("\\d{" + TransaksiTxnKodeHelper.KODE_LENGTH + "}")) {
      return resolvePelunasanIdentifier(trimmed, loginUserId, requireEligible, ignoreReversalId);
    }

    var parsed = TransaksiTxnKodeHelper.parse(trimmed);
    String kode = parsed.full();

    if (TransaksiTxnCodes.REVERSAL.equals(parsed.xx())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Transaksi Reversal (kode 14) tidak dapat di-reversal lagi.");
    }
    if (!TransaksiTxnCodes.isReversibleSource(parsed.xx())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Jenis transaksi (XX=" + parsed.xx() + ") tidak dapat di-reversal.");
    }

    SourceCtx found = findByKode(kode);
    if (found == null) {
      SourceCtx pelunasan = findPelunasanByIdentifierOrNull(kode);
      if (pelunasan != null) {
        return applyGates(pelunasan, loginUserId, requireEligible, ignoreReversalId);
      }
      throw new ApiException(
          HttpStatus.NOT_FOUND,
          "Transaksi dengan kode tersebut tidak ditemukan. Pastikan kode benar dan transaksi sudah POSTED.");
    }
    return applyGates(found, loginUserId, requireEligible, ignoreReversalId);
  }

  private SourceCtx applyGates(
      SourceCtx found, Long loginUserId, boolean requireEligible, Long ignoreReversalId) {
    String reason = null;
    boolean dropping = TransaksiReversal.SRC_LOAN_ACTIVATION.equals(found.sourceTable());
    boolean pelunasan = TransaksiReversal.SRC_EARLY_PAYOFF.equals(found.sourceTable());
    boolean persediaan =
        TransaksiPersediaanReversalKomplemenService.isPersediaanSource(found.sourceTable());
    boolean amor = TransaksiInventarisBddReversalKomplemenService.isAmorSource(found.sourceTable());
    if (found.userTransaksiId() == null) {
      reason =
          dropping
              ? TransaksiDroppingReversalKomplemenService.MSG_PENGAJU_TIDAK_DITEMUKAN
              : "Hanya transaksi milik Anda yang dapat di-reversal.";
    } else if (!loginUserId.equals(found.userTransaksiId())) {
      reason = "Hanya transaksi milik Anda yang dapat di-reversal.";
    } else if (dropping && !LoanContractStatus.ACTIVE.equals(found.status())) {
      reason = "Transaksi sudah di-reversal atau status tidak eligible.";
    } else if (!dropping && !"POSTED".equals(found.status())) {
      reason = "Transaksi sudah di-reversal atau status tidak eligible.";
    } else if (found.tanggal() == null || !systemDate().equals(found.tanggal())) {
      reason = "Reversal hanya untuk transaksi tanggal sistem hari ini.";
    } else if (!pelunasan
        && !dropping
        && !persediaan
        && !amor
        && (found.kodeTransaksi() == null || found.kodeTransaksi().isBlank())) {
      reason = "Transaksi tidak punya kode; tidak dapat di-reversal.";
    } else if (hasBlockingReversal(found.sourceTable(), found.sourceId(), ignoreReversalId)) {
      reason = "Transaksi ini sudah di-reversal atau masih menunggu otorisasi reversal.";
    } else if (TransaksiReversal.SRC_LEDGER_LOKAL.equals(found.sourceTable())) {
      if (found.lines() == null || found.lines().isEmpty()) {
        reason = "Baris Ledger Lokal sumber tidak lengkap; tidak bisa mirror jurnal.";
      } else if (!hasDebetAndKredit(found.lines())) {
        reason =
            "Baris Ledger Lokal sumber harus punya Debet dan Kredit; tidak bisa mirror jurnal.";
      } else if (!linesBalanced(found.lines())) {
        reason =
            "Baris Ledger Lokal sumber tidak seimbang (Σ Debet ≠ Σ Kredit); tidak bisa mirror jurnal.";
      } else if (!hasSourceJournal(found)) {
        reason = "Jurnal transaksi sumber tidak ditemukan; tidak bisa mirror reversal.";
      } else {
        TransaksiLedgerLokal ledger =
            ledgerLokalRepository.findById(found.sourceId()).orElse(null);
        if (ledger != null) {
          reason = ledgerKomplemenService.alasanTidakDapatDiundo(ledger);
        }
      }
    } else if (TransaksiReversal.SRC_EARLY_PAYOFF.equals(found.sourceTable())) {
      TransaksiEarlyPayoff payoff = earlyPayoffRepository.findById(found.sourceId()).orElse(null);
      reason = pelunasanKomplemenService.alasanTidakDapatDiundo(payoff);
      if (reason == null && !hasSourceJournal(found)) {
        reason = "Jurnal transaksi sumber tidak ditemukan; tidak bisa mirror reversal.";
      }
    } else if (dropping) {
      reason = droppingKomplemenService.alasanTidakDapatDiundo(found.sourceId());
      if (reason == null && !hasSourceJournal(found)) {
        reason = "Jurnal transaksi sumber tidak ditemukan; tidak bisa mirror reversal.";
      }
    } else if (persediaan) {
      reason = persediaanKomplemenService.alasanTidakDapatDiundo(found.sourceTable(), found.sourceId());
      if (reason == null && !hasSourceJournal(found)) {
        reason = "Jurnal transaksi sumber tidak ditemukan; tidak bisa mirror reversal.";
      }
    } else if (amor) {
      reason =
          inventarisBddKomplemenService.alasanTidakDapatDiundo(found.sourceTable(), found.sourceId());
      if (reason == null && !hasSourceJournal(found)) {
        reason = "Jurnal transaksi sumber tidak ditemukan; tidak bisa mirror reversal.";
      }
    } else if (found.coaDebitId() == null || found.coaCreditId() == null) {
      reason = "Snapshot COA transaksi sumber tidak lengkap; tidak bisa mirror jurnal.";
    } else if (!hasSourceJournal(found)) {
      reason = "Jurnal transaksi sumber tidak ditemukan; tidak bisa mirror reversal.";
    }

    if (reason == null) {
      reason = turunanService.alasanTurunan(found.sourceTable(), found.sourceId());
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

  private boolean hasSourceJournal(SourceCtx found) {
    return !loadJournalsForSource(found).isEmpty();
  }

  private SourceCtx resolvePelunasanIdentifier(
      String identifierRaw, Long loginUserId, boolean requireEligible, Long ignoreReversalId) {
    if (identifierRaw == null || identifierRaw.isBlank()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Identifier pelunasan wajib diisi (id pelunasan atau nomor rekening).");
    }
    SourceCtx found = findPelunasanByIdentifierOrNull(identifierRaw.trim());
    if (found == null) {
      throw new ApiException(
          HttpStatus.NOT_FOUND,
          "Pelunasan dipercepat tidak ditemukan. Pastikan id atau nomor rekening benar dan pelunasan sudah POSTED.");
    }
    return applyGates(found, loginUserId, requireEligible, ignoreReversalId);
  }

  private SourceCtx resolvePelunasanById(
      Long payoffId, Long loginUserId, boolean requireEligible, Long ignoreReversalId) {
    if (payoffId == null) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Pelunasan sumber tidak ditemukan.");
    }
    TransaksiEarlyPayoff row =
        earlyPayoffRepository
            .findById(payoffId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Pelunasan sumber tidak ditemukan."));
    return applyGates(SourceCtx.fromPayoff(row), loginUserId, requireEligible, ignoreReversalId);
  }

  private SourceCtx resolveDroppingIdentifier(
      String identifierRaw, Long loginUserId, boolean requireEligible, Long ignoreReversalId) {
    if (identifierRaw == null || identifierRaw.isBlank()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Identifier dropping wajib diisi (nomor kontrak atau nomor rekening).");
    }
    SourceCtx found = findDroppingByIdentifierOrNull(identifierRaw.trim());
    if (found == null) {
      throw new ApiException(
          HttpStatus.NOT_FOUND,
          "Dropping / aktivasi tidak ditemukan. Pastikan nomor kontrak atau nomor rekening benar.");
    }
    return applyGates(found, loginUserId, requireEligible, ignoreReversalId);
  }

  private SourceCtx resolveDroppingById(
      Long loanContractId,
      String identifier,
      Long loginUserId,
      boolean requireEligible,
      Long ignoreReversalId) {
    if (loanContractId == null) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Dropping sumber tidak ditemukan.");
    }
    LoanContract loan =
        loanContractRepository
            .findById(loanContractId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Dropping sumber tidak ditemukan."));
    return applyGates(
        SourceCtx.fromDropping(droppingKomplemenService.resolve(loan, identifier)),
        loginUserId,
        requireEligible,
        ignoreReversalId);
  }

  private SourceCtx findDroppingByIdentifierOrNull(String identifier) {
    if (identifier == null || identifier.isBlank()) {
      return null;
    }
    String trimmed = identifier.trim();
    LoanContract loan = loanContractRepository.findByNomorRekeningKredit(trimmed).orElse(null);
    if (loan == null) {
      loan = loanContractRepository.findByNomorKontrak(trimmed).orElse(null);
    }
    if (loan == null) {
      return null;
    }
    return SourceCtx.fromDropping(droppingKomplemenService.resolve(loan, trimmed));
  }

  private SourceCtx findPelunasanByIdentifierOrNull(String identifier) {
    if (identifier == null || identifier.isBlank()) {
      return null;
    }
    String trimmed = identifier.trim();
    List<TransaksiEarlyPayoff> posted =
        earlyPayoffRepository.findByNomorRekeningKreditAndStatusOrderByIdDesc(
            trimmed, TransaksiEarlyPayoff.STATUS_POSTED);
    if (posted != null && !posted.isEmpty()) {
      if (posted.size() > 1) {
        throw new ApiException(
            HttpStatus.CONFLICT,
            "Ditemukan lebih dari satu pelunasan POSTED untuk rekening ini. Gunakan id pelunasan.");
      }
      return SourceCtx.fromPayoff(posted.get(0));
    }
    if (trimmed.chars().allMatch(Character::isDigit)) {
      try {
        long id = Long.parseLong(trimmed);
        var byId = earlyPayoffRepository.findById(id);
        if (byId.isPresent()) {
          return SourceCtx.fromPayoff(byId.get());
        }
      } catch (NumberFormatException ignored) {
        // norek bisa digit panjang
      }
    }
    return null;
  }

  private static String keteranganSistemReversal(SourceCtx src) {
    String label =
        TransaksiReversal.SRC_EARLY_PAYOFF.equals(src.sourceTable())
            ? "Pelunasan dipercepat"
            : TransaksiReversal.SRC_LOAN_ACTIVATION.equals(src.sourceTable())
                ? "Dropping / aktivasi kredit"
                : TransaksiPersediaanReversalKomplemenService.isPersediaanSource(src.sourceTable())
                        || TransaksiInventarisBddReversalKomplemenService.isAmorSource(
                            src.sourceTable())
                    ? src.keterangan()
                    : TransaksiTxnCodes.labelOf(src.txnCode());
    String identifier =
        src.kodeTransaksi() != null && !src.kodeTransaksi().isBlank()
            ? src.kodeTransaksi()
            : String.valueOf(src.sourceId());
    return "Reversal — " + label + " (" + identifier + ")";
  }

  static boolean tampakIdentifierInventarisAtauBdd(String raw) {
    if (raw == null || raw.isBlank()) {
      return false;
    }
    String trimmed = raw.trim();
    String upper = trimmed.toUpperCase(Locale.ROOT);
    return upper.startsWith("INV") || trimmed.startsWith("#");
  }

  private SourceCtx findByKode(String kode) {
    var dep = depositRepository.findByKodeTransaksi(kode);
    if (dep.isPresent()) {
      TransaksiDeposit d = dep.get();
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
    var ledger = ledgerLokalRepository.findByKodeTransaksi(kode);
    if (ledger.isPresent()) {
      TransaksiLedgerLokal row = ledger.get();
      List<TransaksiLedgerLokalLine> lines =
          ledgerLokalLineRepository.findByLedgerIdOrderByLineNoAsc(row.getId());
      return SourceCtx.fromLedger(row, lines);
    }
    return null;
  }

  private static boolean hasDebetAndKredit(List<SourceLine> lines) {
    boolean hasD = false;
    boolean hasC = false;
    for (SourceLine line : lines) {
      if (TransaksiLedgerLokalLine.SIDE_DEBET.equals(line.side())) {
        hasD = true;
      } else if (TransaksiLedgerLokalLine.SIDE_KREDIT.equals(line.side())) {
        hasC = true;
      }
    }
    return hasD && hasC;
  }

  private static boolean linesBalanced(List<SourceLine> lines) {
    BigDecimal sumD = BigDecimal.ZERO;
    BigDecimal sumC = BigDecimal.ZERO;
    for (SourceLine line : lines) {
      if (line.nominal() == null || line.nominal().compareTo(BigDecimal.ZERO) <= 0) {
        return false;
      }
      if (TransaksiLedgerLokalLine.SIDE_DEBET.equals(line.side())) {
        sumD = sumD.add(line.nominal());
      } else if (TransaksiLedgerLokalLine.SIDE_KREDIT.equals(line.side())) {
        sumC = sumC.add(line.nominal());
      } else {
        return false;
      }
    }
    return sumD.compareTo(BigDecimal.ZERO) > 0 && sumD.compareTo(sumC) == 0;
  }

  private boolean hasBlockingReversal(
      String sourceTable, Long sourceId, Long ignoreReversalId) {
    if (ignoreReversalId == null) {
      return reversalRepository.existsBySourceTableAndSourceIdAndStatusIn(
          sourceTable, sourceId, BLOCKING_REV_STATUS);
    }
    return reversalRepository.existsBySourceTableAndSourceIdAndStatusInAndIdNot(
        sourceTable, sourceId, BLOCKING_REV_STATUS, ignoreReversalId);
  }

  private TransaksiReversalLookupResponse toLookup(SourceCtx src) {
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
    List<JournalLine> journalLines = journalLinesOf(src);
    List<TransaksiReversalLookupLineResponse> lookupLines =
        src.lines().stream()
            .map(
                l ->
                    new TransaksiReversalLookupLineResponse(
                        l.lineNo(),
                        l.side(),
                        l.coaId(),
                        l.nominal(),
                        l.keterangan(),
                        cabangIfLineMatches(journalLines, l)))
            .toList();
    String kodeCabangDebit = singleCabangFor(journalLines, src.coaDebitId(), JournalLine.SIDE_DEBET);
    String kodeCabangKredit =
        singleCabangFor(journalLines, src.coaCreditId(), JournalLine.SIDE_KREDIT);
    UserAccount pemilik =
        src.userTransaksiId() == null
            ? null
            : userAccountRepository.findById(src.userTransaksiId()).orElse(null);
    return new TransaksiReversalLookupResponse(
        src.kodeTransaksi(),
        src.txnCode(),
        TransaksiReversal.SRC_EARLY_PAYOFF.equals(src.sourceTable())
            ? "Pelunasan dipercepat"
            : TransaksiReversal.SRC_LOAN_ACTIVATION.equals(src.sourceTable())
                ? "Dropping / aktivasi kredit"
                : TransaksiPersediaanReversalKomplemenService.isPersediaanSource(src.sourceTable())
                        || TransaksiInventarisBddReversalKomplemenService.isAmorSource(
                            src.sourceTable())
                    ? src.keterangan()
                    : TransaksiTxnCodes.labelOf(src.txnCode()),
        src.sourceTable(),
        src.sourceId(),
        src.status(),
        src.tanggal(),
        src.nominal(),
        src.keterangan(),
        src.userTransaksiId(),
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
        src.createdAt(),
        lookupLines,
        kodeCabangDebit,
        kodeCabangKredit,
        jenisLookup(src),
        identifierLookup(src),
        pemilik == null ? null : pemilik.getUsername(),
        pemilik == null ? null : pemilik.getFullName(),
        journalsOf(src),
        komplemenOf(src),
        turunanOf(src));
  }

  private String jenisLookup(SourceCtx src) {
    if (TransaksiReversal.SRC_EARLY_PAYOFF.equals(src.sourceTable())) {
      return TransaksiReversal.JENIS_PELUNASAN_DIPERCEPAT;
    }
    if (TransaksiReversal.SRC_LOAN_ACTIVATION.equals(src.sourceTable())) {
      return TransaksiReversal.JENIS_DROPPING;
    }
    if (TransaksiPersediaanReversalKomplemenService.isPersediaanSource(src.sourceTable())
        || TransaksiInventarisBddReversalKomplemenService.isAmorSource(src.sourceTable())) {
      return src.channelOrMetode();
    }
    return "TELLER";
  }

  private static String identifierLookup(SourceCtx src) {
    if (TransaksiReversal.SRC_EARLY_PAYOFF.equals(src.sourceTable()) && src.sourceId() != null) {
      return String.valueOf(src.sourceId());
    }
    if (src.kodeTransaksi() != null && !src.kodeTransaksi().isBlank()) {
      return src.kodeTransaksi();
    }
    return src.sourceId() == null ? null : String.valueOf(src.sourceId());
  }

  private List<TransaksiReversalLookupJournalResponse> journalsOf(SourceCtx src) {
    List<TransaksiReversalLookupJournalResponse> out = new ArrayList<>();
    for (JournalEntry entry : loadJournalsForSource(src)) {
      List<JournalLine> lines =
          journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(entry.getId());
      List<TransaksiReversalLookupLineResponse> mapped = new ArrayList<>();
      if (lines != null) {
        for (JournalLine line : lines) {
          String ket = line.getKeteranganSistem();
          if (ket == null || ket.isBlank()) {
            ket = line.getKeteranganUser();
          }
          mapped.add(
              new TransaksiReversalLookupLineResponse(
                  line.getLineNo(),
                  line.getSide(),
                  line.getCoaId(),
                  line.getNominal(),
                  ket,
                  line.getKodeCabang()));
        }
      }
      out.add(
          new TransaksiReversalLookupJournalResponse(
              entry.getId(), entry.getEventType(), entry.getKeterangan(), mapped));
    }
    return out;
  }

  private List<TransaksiReversalKomplemenResponse> komplemenOf(SourceCtx src) {
    List<TransaksiReversalKomplemenResponse> out = new ArrayList<>();
    if (src == null || src.sourceTable() == null) {
      return out;
    }
    switch (src.sourceTable()) {
      case TransaksiReversal.SRC_DEPOSIT -> {
        addTitipanPreview(out, src.loanContractId(), src.nominal(), true);
        out.add(statusSumber(src.status()));
      }
      case TransaksiReversal.SRC_WITHDRAWAL -> {
        addTitipanPreview(out, src.loanContractId(), src.nominal(), false);
        out.add(statusSumber(src.status()));
      }
      case TransaksiReversal.SRC_TRANSFER -> {
        TransaksiTransfer t = transferRepository.findById(src.sourceId()).orElse(null);
        if (t != null) {
          addTitipanPreview(out, t.getLoanContractIdSumber(), t.getNominal(), false);
          addTitipanPreview(out, t.getLoanContractIdTujuan(), t.getNominal(), true);
        }
        out.add(statusSumber(src.status()));
      }
      case TransaksiReversal.SRC_INCOME -> {
        TransaksiIncome row = incomeRepository.findById(src.sourceId()).orElse(null);
        if (row != null
            && TransaksiIncome.CHANNEL_TITIPAN.equals(row.getChannel())
            && row.getLoanContractId() != null) {
          addTitipanPreview(out, row.getLoanContractId(), row.getNominal(), false);
        }
        out.add(statusSumber(src.status()));
      }
      case TransaksiReversal.SRC_EXPENSE -> {
        TransaksiExpense row = expenseRepository.findById(src.sourceId()).orElse(null);
        if (row != null
            && TransaksiExpense.CHANNEL_TITIPAN.equals(row.getChannel())
            && row.getLoanContractId() != null) {
          addTitipanPreview(out, row.getLoanContractId(), row.getNominal(), false);
        }
        out.add(statusSumber(src.status()));
      }
      case TransaksiReversal.SRC_KAS_KASANAH -> {
        out.add(
            new TransaksiReversalKomplemenResponse(
                "Stok pecahan vault", "setelah posting", "dikembalikan sesuai transaksi sumber"));
        out.add(statusSumber(src.status()));
      }
      case TransaksiReversal.SRC_LEDGER_LOKAL -> {
        TransaksiLedgerLokal ledger = ledgerLokalRepository.findById(src.sourceId()).orElse(null);
        List<TransaksiReversalKomplemenResponse> preview =
            ledgerKomplemenService.previewKomplemen(ledger);
        if (preview != null) {
          out.addAll(preview);
        }
      }
      case TransaksiReversal.SRC_EARLY_PAYOFF -> {
        TransaksiEarlyPayoff payoff = earlyPayoffRepository.findById(src.sourceId()).orElse(null);
        List<TransaksiReversalKomplemenResponse> preview =
            pelunasanKomplemenService.previewKomplemen(payoff);
        if (preview != null) {
          out.addAll(preview);
        }
      }
      case TransaksiReversal.SRC_LOAN_ACTIVATION -> {
        List<TransaksiReversalKomplemenResponse> preview =
            droppingKomplemenService.previewKomplemen(src.sourceId());
        if (preview != null) {
          out.addAll(preview);
        }
      }
      default -> {
        if (TransaksiPersediaanReversalKomplemenService.isPersediaanSource(src.sourceTable())) {
          List<TransaksiReversalKomplemenResponse> preview =
              persediaanKomplemenService.previewKomplemen(src.sourceTable(), src.sourceId());
          if (preview != null) {
            out.addAll(preview);
          }
        } else if (TransaksiInventarisBddReversalKomplemenService.isAmorSource(src.sourceTable())) {
          List<TransaksiReversalKomplemenResponse> preview =
              inventarisBddKomplemenService.previewKomplemen(src.sourceTable(), src.sourceId());
          if (preview != null) {
            out.addAll(preview);
          }
        } else {
          out.add(statusSumber(src.status()));
        }
      }
    }
    return out;
  }

  private List<String> turunanOf(SourceCtx src) {
    List<String> daftar = turunanService.daftarTurunan(src.sourceTable(), src.sourceId());
    if (daftar != null && !daftar.isEmpty()) {
      return daftar;
    }
    if (src.ineligibleReason() != null
        && src.ineligibleReason().startsWith(TransaksiReversalTurunanService.MSG_PREFIX)) {
      return TransaksiReversalTurunanService.pecahDaftar(src.ineligibleReason());
    }
    return List.of();
  }

  private void addTitipanPreview(
      List<TransaksiReversalKomplemenResponse> out,
      Long loanContractId,
      BigDecimal nominal,
      boolean titipanNaikSaatPosting) {
    if (loanContractId == null) {
      return;
    }
    ContractBalance bal = balanceRepository.findById(loanContractId).orElse(null);
    if (bal == null || bal.getSaldoTitipan() == null || nominal == null) {
      out.add(
          new TransaksiReversalKomplemenResponse(
              "Saldo titipan kontrak #" + loanContractId, "-", "dikembalikan"));
      return;
    }
    BigDecimal after =
        titipanNaikSaatPosting
            ? bal.getSaldoTitipan().subtract(nominal)
            : bal.getSaldoTitipan().add(nominal);
    out.add(
        new TransaksiReversalKomplemenResponse(
            "Saldo titipan kontrak #" + loanContractId,
            bal.getSaldoTitipan().toPlainString(),
            after.toPlainString()));
  }

  private static TransaksiReversalKomplemenResponse statusSumber(String status) {
    return new TransaksiReversalKomplemenResponse("Status sumber", status, "REVERSED");
  }

  private List<TransaksiReversalKandidatResponse> listKandidatPelunasan(
      String identifier, Long loginUserId, LocalDate hariIni) {
    List<TransaksiReversalKandidatResponse> out = new ArrayList<>();
    List<TransaksiEarlyPayoff> posted =
        earlyPayoffRepository.findByNomorRekeningKreditAndStatusOrderByIdDesc(
            identifier, TransaksiEarlyPayoff.STATUS_POSTED);
    if (posted != null) {
      for (TransaksiEarlyPayoff row : posted) {
        if (!loginUserId.equals(row.getUserPengajuId())) {
          continue;
        }
        if (row.getTanggalSistem() == null || !hariIni.equals(row.getTanggalSistem())) {
          continue;
        }
        out.add(kandidatPelunasan(row));
      }
    }
    if (out.isEmpty() && identifier.chars().allMatch(Character::isDigit)) {
      try {
        long id = Long.parseLong(identifier);
        earlyPayoffRepository
            .findById(id)
            .filter(row -> loginUserId.equals(row.getUserPengajuId()))
            .ifPresent(row -> out.add(kandidatPelunasan(row)));
      } catch (NumberFormatException ignored) {
        // norek bisa digit panjang
      }
    }
    return out;
  }

  private static TransaksiReversalKandidatResponse kandidatPelunasan(TransaksiEarlyPayoff row) {
    return new TransaksiReversalKandidatResponse(
        TransaksiReversal.JENIS_PELUNASAN_DIPERCEPAT,
        String.valueOf(row.getId()),
        "Pelunasan dipercepat " + row.getNomorRekeningKredit(),
        row.getTanggalSistem(),
        row.getTotal(),
        row.getId(),
        null,
        row.getStatus());
  }

  private List<TransaksiReversalKandidatResponse> listKandidatDropping(
      String identifier, Long loginUserId, LocalDate hariIni) {
    SourceCtx found = findDroppingByIdentifierOrNull(identifier);
    if (found == null) {
      return List.of();
    }
    if (found.userTransaksiId() == null || !loginUserId.equals(found.userTransaksiId())) {
      return List.of();
    }
    if (found.tanggal() == null || !hariIni.equals(found.tanggal())) {
      return List.of();
    }
    return List.of(
        new TransaksiReversalKandidatResponse(
            TransaksiReversal.JENIS_DROPPING,
            identifierLookup(found),
            "Dropping / aktivasi kredit",
            found.tanggal(),
            found.nominal(),
            found.sourceId(),
            null,
            found.status()));
  }

  private List<JournalLine> journalLinesOf(SourceCtx src) {
    if (src.sourceTable() == null || src.sourceId() == null) {
      return List.of();
    }
    if (TransaksiReversal.SRC_EARLY_PAYOFF.equals(src.sourceTable())
        || TransaksiReversal.SRC_LOAN_ACTIVATION.equals(src.sourceTable())
        || TransaksiPersediaanReversalKomplemenService.isPersediaanSource(src.sourceTable())
        || TransaksiInventarisBddReversalKomplemenService.isAmorSource(src.sourceTable())) {
      List<JournalLine> all = new ArrayList<>();
      for (JournalEntry entry : loadJournalsForSource(src)) {
        all.addAll(journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(entry.getId()));
      }
      return all;
    }
    return journalEntryRepository
        .findFirstBySourceTypeAndSourceIdOrderByIdAsc(src.sourceTable(), src.sourceId())
        .map(entry -> journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(entry.getId()))
        .orElse(List.of());
  }

  /** Cabang hanya bila nomor baris jurnal sama dan COA serta sisi cocok. */
  private static String cabangIfLineMatches(List<JournalLine> journalLines, SourceLine line) {
    for (JournalLine journalLine : journalLines) {
      if (journalLine.getLineNo() != line.lineNo()) {
        continue;
      }
      if (journalLine.getCoaId() == null || !journalLine.getCoaId().equals(line.coaId())) {
        return null;
      }
      if (journalLine.getSide() == null || !journalLine.getSide().equals(line.side())) {
        return null;
      }
      String tag = journalLine.getKodeCabang();
      return tag == null || tag.isBlank() ? null : tag.trim();
    }
    return null;
  }

  /** Satu tag bila semua baris sisi+COA itu sama. Lebih dari satu tag → null. */
  private static String singleCabangFor(List<JournalLine> journalLines, Long coaId, String side) {
    if (coaId == null || journalLines.isEmpty()) {
      return null;
    }
    String found = null;
    for (JournalLine journalLine : journalLines) {
      if (!coaId.equals(journalLine.getCoaId()) || !side.equals(journalLine.getSide())) {
        continue;
      }
      String tag = journalLine.getKodeCabang();
      tag = tag == null || tag.isBlank() ? null : tag.trim();
      if (tag == null) {
        continue;
      }
      if (found == null) {
        found = tag;
      } else if (!found.equals(tag)) {
        return null;
      }
    }
    return found;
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

  private ContractBalance requireBalance(Long loanContractId) {
    return balanceRepository
        .findById(loanContractId)
        .orElseThrow(
            () -> new ApiException(HttpStatus.CONFLICT, "Saldo kontrak tidak ditemukan."));
  }

  private LocalDate systemDate() {
    return systemDateService.current();
  }

  /**
   * Header cetak bersifat opsional: gagal menyusun header tidak membatalkan reversal yang sudah
   * POSTED.
   */
  private PrintValidasiHeader resolvePrintValidasi(TransaksiReversalResponse reversal) {
    if (reversal == null || reversal.id() == null) {
      return null;
    }
    try {
      return printValidasiService.resolveReversalPosted(reversal.id());
    } catch (RuntimeException ex) {
      return null;
    }
  }

  private TransaksiReversalResponse toResponse(TransaksiReversal rev) {
    return new TransaksiReversalResponse(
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
        req.getDecidedAt(),
        req.isViaEdge());
  }

  /** Internal resolved source transaction. */
  private record SourceLine(
      int lineNo, String side, Long coaId, BigDecimal nominal, String keterangan) {}

  private record SourceCtx(
      String sourceTable,
      Long sourceId,
      String txnCode,
      String kodeTransaksi,
      Long userTransaksiId,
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
      String ineligibleReason,
      List<SourceLine> lines) {

    SourceCtx withEligible() {
      return new SourceCtx(
          sourceTable,
          sourceId,
          txnCode,
          kodeTransaksi,
          userTransaksiId,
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
          null,
          lines);
    }

    SourceCtx withIneligible(String reason) {
      return new SourceCtx(
          sourceTable,
          sourceId,
          txnCode,
          kodeTransaksi,
          userTransaksiId,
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
          reason,
          lines);
    }

    static SourceCtx fromDeposit(TransaksiDeposit d) {
      return new SourceCtx(
          TransaksiReversal.SRC_DEPOSIT,
          d.getId(),
          d.getTxnCode(),
          d.getKodeTransaksi(),
          d.getUserTransaksiId(),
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
          null,
          List.of());
    }

    static SourceCtx fromWithdrawal(TransaksiWithdrawal w) {
      return new SourceCtx(
          TransaksiReversal.SRC_WITHDRAWAL,
          w.getId(),
          w.getTxnCode(),
          w.getKodeTransaksi(),
          w.getUserTransaksiId(),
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
          null,
          List.of());
    }

    static SourceCtx fromTransfer(TransaksiTransfer t) {
      Long coa = t.getCoaTitipanId();
      return new SourceCtx(
          TransaksiReversal.SRC_TRANSFER,
          t.getId(),
          t.getTxnCode(),
          t.getKodeTransaksi(),
          t.getUserTransaksiId(),
          t.getStatus(),
          t.getTanggalTransfer(),
          t.getNominal(),
          t.getKeterangan(),
          TransaksiTxnCodes.PEMINDAHBUKUAN,
          null,
          t.getNomorRekeningSumber(),
          t.getNomorRekeningTujuan(),
          coa,
          coa,
          t.getLoanContractIdSumber(),
          t.getCreatedAt(),
          false,
          null,
          List.of());
    }

    static SourceCtx fromIncome(TransaksiIncome i) {
      return new SourceCtx(
          TransaksiReversal.SRC_INCOME,
          i.getId(),
          i.getTxnCode(),
          i.getKodeTransaksi(),
          i.getUserTransaksiId(),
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
          null,
          List.of());
    }

    static SourceCtx fromExpense(TransaksiExpense e) {
      return new SourceCtx(
          TransaksiReversal.SRC_EXPENSE,
          e.getId(),
          e.getTxnCode(),
          e.getKodeTransaksi(),
          e.getUserTransaksiId(),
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
          null,
          List.of());
    }

    static SourceCtx fromKas(TransaksiKasKasanah k) {
      return new SourceCtx(
          TransaksiReversal.SRC_KAS_KASANAH,
          k.getId(),
          k.getTxnCode(),
          k.getKodeTransaksi(),
          k.getUserTransaksiId(),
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
          null,
          List.of());
    }

    static SourceCtx fromLedger(TransaksiLedgerLokal l, List<TransaksiLedgerLokalLine> lines) {
      List<SourceLine> mirror =
          lines == null
              ? List.of()
              : lines.stream()
                  .map(
                      x ->
                          new SourceLine(
                              x.getLineNo(),
                              x.getSide(),
                              x.getCoaId(),
                              x.getNominal(),
                              x.getKeterangan()))
                  .toList();
      return new SourceCtx(
          TransaksiReversal.SRC_LEDGER_LOKAL,
          l.getId(),
          l.getTxnCode(),
          l.getKodeTransaksi(),
          l.getUserTransaksiId(),
          l.getStatus(),
          l.getTanggalTransaksi(),
          l.getNominal(),
          TransaksiTxnCodes.labelOf(TransaksiTxnCodes.LEDGER_LOKAL),
          TransaksiTxnCodes.LEDGER_LOKAL,
          null,
          null,
          null,
          null,
          null,
          null,
          l.getCreatedAt(),
          false,
          null,
          Collections.unmodifiableList(mirror));
    }

    static SourceCtx fromPayoff(TransaksiEarlyPayoff ep) {
      String identifier =
          ep.getNomorRekeningKredit() != null && !ep.getNomorRekeningKredit().isBlank()
              ? ep.getNomorRekeningKredit()
              : String.valueOf(ep.getId());
      return new SourceCtx(
          TransaksiReversal.SRC_EARLY_PAYOFF,
          ep.getId(),
          null,
          identifier,
          ep.getUserPengajuId(),
          ep.getStatus(),
          ep.getTanggalSistem(),
          ep.getTotal(),
          "Pelunasan dipercepat",
          "TITIPAN",
          ep.getNomorRekeningKredit(),
          null,
          null,
          null,
          null,
          ep.getLoanContractId(),
          ep.getCreatedAt(),
          false,
          null,
          List.of());
    }

    static SourceCtx fromAmor(TransaksiInventarisBddReversalKomplemenService.AmorSource src) {
      return new SourceCtx(
          src.sourceTable(),
          src.sourceId(),
          null,
          src.identifier(),
          src.userId(),
          src.status(),
          src.tanggal(),
          src.nominal(),
          src.keterangan(),
          src.jenis(),
          null,
          null,
          null,
          null,
          null,
          null,
          src.createdAt(),
          false,
          null,
          List.of());
    }

    static SourceCtx fromPersediaan(
        TransaksiPersediaanReversalKomplemenService.PersediaanSource src) {
      return new SourceCtx(
          src.sourceTable(),
          src.sourceId(),
          null,
          src.identifier(),
          src.userId(),
          src.status(),
          src.tanggal(),
          src.nominal(),
          src.keterangan(),
          src.jenis(),
          null,
          null,
          null,
          null,
          null,
          src.loanContractId(),
          src.createdAt(),
          false,
          null,
          List.of());
    }

    static SourceCtx fromDropping(TransaksiDroppingReversalKomplemenService.DroppingSource src) {
      return new SourceCtx(
          TransaksiReversal.SRC_LOAN_ACTIVATION,
          src.loanContractId(),
          null,
          src.identifier(),
          src.pengajuId(),
          src.status(),
          src.tanggal(),
          src.plafon(),
          "Dropping / aktivasi kredit",
          null,
          src.nomorRekening(),
          null,
          null,
          null,
          null,
          src.loanContractId(),
          src.createdAt(),
          false,
          null,
          List.of());
    }
  }
}
