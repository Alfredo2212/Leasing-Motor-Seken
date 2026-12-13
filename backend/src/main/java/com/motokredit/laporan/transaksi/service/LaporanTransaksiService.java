package com.motokredit.laporan.transaksi.service;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.accounting.service.JurnalAttributionHelper;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.accounting.service.JurnalQueryService;
import com.motokredit.accounting.web.dto.JournalEntryResponse;
import com.motokredit.accounting.web.dto.JournalLineResponse;
import com.motokredit.laporan.transaksi.repo.LaporanTransaksiRepository;
import com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiDetailResponse;
import com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiJournalLineResponse;
import com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiListItemResponse;
import com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiListResponse;
import com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiListRow;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.otorisasi.service.OtorisasiAuthorizedByResolver;
import com.motokredit.transaksi.domain.TransaksiDeposit;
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
import com.motokredit.transaksi.repo.TransaksiExpenseRepository;
import com.motokredit.transaksi.repo.TransaksiIncomeRepository;
import com.motokredit.transaksi.repo.TransaksiKasKasanahRepository;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalLineRepository;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalRepository;
import com.motokredit.transaksi.repo.TransaksiReversalRepository;
import com.motokredit.transaksi.repo.TransaksiTransferRepository;
import com.motokredit.transaksi.repo.TransaksiWithdrawalRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LaporanTransaksiService {

  private static final Set<String> DEPOSIT_CODES =
      Set.of(TransaksiTxnCodes.SETORAN_TUNAI, TransaksiTxnCodes.SETORAN_NON_TUNAI);
  private static final Set<String> WITHDRAWAL_CODES =
      Set.of(TransaksiTxnCodes.PENARIKAN_TUNAI, TransaksiTxnCodes.PENARIKAN_NON_TUNAI);
  private static final Set<String> TRANSFER_CODES = Set.of(TransaksiTxnCodes.PEMINDAHBUKUAN);
  private static final Set<String> INCOME_CODES =
      Set.of(
          TransaksiTxnCodes.PENDAPATAN_TUNAI,
          TransaksiTxnCodes.PENDAPATAN_NON_TUNAI,
          TransaksiTxnCodes.PENDAPATAN_TITIPAN);
  private static final Set<String> EXPENSE_CODES =
      Set.of(
          TransaksiTxnCodes.BIAYA_TUNAI,
          TransaksiTxnCodes.BIAYA_NON_TUNAI,
          TransaksiTxnCodes.BIAYA_TITIPAN);
  private static final Set<String> KAS_KASANAH_CODES =
      Set.of(
          TransaksiTxnCodes.KAS_KASANAH_PENERIMAAN, TransaksiTxnCodes.KAS_KASANAH_PENGEMBALIAN);
  private static final Set<String> LEDGER_LOKAL_CODES = Set.of(TransaksiTxnCodes.LEDGER_LOKAL);
  private static final Set<String> REVERSAL_CODES = Set.of(TransaksiTxnCodes.REVERSAL);

  private static final Set<String> DETAIL_STATUSES_TRX = Set.of("POSTED", "REVERSED");
  private static final String PERINGATAN_JURNAL_HILANG =
      "Jurnal posting tidak ditemukan untuk transaksi ini.";

  private final LaporanTransaksiRepository repository;
  private final SystemDateService systemDateService;
  private final TransaksiDepositRepository depositRepository;
  private final TransaksiWithdrawalRepository withdrawalRepository;
  private final TransaksiTransferRepository transferRepository;
  private final TransaksiIncomeRepository incomeRepository;
  private final TransaksiExpenseRepository expenseRepository;
  private final TransaksiKasKasanahRepository kasKasanahRepository;
  private final TransaksiLedgerLokalRepository ledgerLokalRepository;
  private final TransaksiLedgerLokalLineRepository ledgerLokalLineRepository;
  private final TransaksiReversalRepository reversalRepository;
  private final JournalEntryRepository journalEntryRepository;
  private final JournalLineRepository journalLineRepository;
  private final ChartOfAccountRepository coaRepository;
  private final UserAccountRepository userAccountRepository;
  private final LoanContractRepository loanContractRepository;
  private final DebiturRepository debiturRepository;
  private final OtorisasiAuthorizedByResolver authorizedByResolver;
  private final JurnalQueryService jurnalQueryService;

  public LaporanTransaksiService(
      LaporanTransaksiRepository repository,
      SystemDateService systemDateService,
      TransaksiDepositRepository depositRepository,
      TransaksiWithdrawalRepository withdrawalRepository,
      TransaksiTransferRepository transferRepository,
      TransaksiIncomeRepository incomeRepository,
      TransaksiExpenseRepository expenseRepository,
      TransaksiKasKasanahRepository kasKasanahRepository,
      TransaksiLedgerLokalRepository ledgerLokalRepository,
      TransaksiLedgerLokalLineRepository ledgerLokalLineRepository,
      TransaksiReversalRepository reversalRepository,
      JournalEntryRepository journalEntryRepository,
      JournalLineRepository journalLineRepository,
      ChartOfAccountRepository coaRepository,
      UserAccountRepository userAccountRepository,
      LoanContractRepository loanContractRepository,
      DebiturRepository debiturRepository,
      OtorisasiAuthorizedByResolver authorizedByResolver,
      JurnalQueryService jurnalQueryService) {
    this.repository = repository;
    this.systemDateService = systemDateService;
    this.depositRepository = depositRepository;
    this.withdrawalRepository = withdrawalRepository;
    this.transferRepository = transferRepository;
    this.incomeRepository = incomeRepository;
    this.expenseRepository = expenseRepository;
    this.kasKasanahRepository = kasKasanahRepository;
    this.ledgerLokalRepository = ledgerLokalRepository;
    this.ledgerLokalLineRepository = ledgerLokalLineRepository;
    this.reversalRepository = reversalRepository;
    this.journalEntryRepository = journalEntryRepository;
    this.journalLineRepository = journalLineRepository;
    this.coaRepository = coaRepository;
    this.userAccountRepository = userAccountRepository;
    this.loanContractRepository = loanContractRepository;
    this.debiturRepository = debiturRepository;
    this.authorizedByResolver = authorizedByResolver;
    this.jurnalQueryService = jurnalQueryService;
  }

  /**
   * Layer 1: daftar bukti transaksi (XX 01–15). Default {@code from}/{@code to} = tanggal
   * sistem. Semua user (bukan hanya milik sendiri) bila menu diizinkan.
   */
  @Transactional(readOnly = true)
  public LaporanTransaksiListResponse list(
      LocalDate from,
      LocalDate to,
      Long userId,
      String txnCode,
      String q,
      String cabangFilter,
      List<String> mlScope) {
    LocalDate tanggalSistem = systemDateService.current();
    LocalDate rangeFrom = from != null ? from : tanggalSistem;
    LocalDate rangeTo = to != null ? to : tanggalSistem;
    if (mlScope == null || mlScope.isEmpty()) {
      return new LaporanTransaksiListResponse(tanggalSistem, rangeFrom, rangeTo, List.of());
    }
    if (rangeFrom.isAfter(rangeTo)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Tanggal dari tidak boleh setelah tanggal sampai.");
    }

    String txn = blankToNull(txnCode);
    String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
    boolean qBlank = needle.isEmpty();
    String like = qBlank ? "%" : "%" + needle + "%";

    List<LaporanTransaksiListRow> rows = new ArrayList<>();
    if (include(txn, DEPOSIT_CODES)) {
      rows.addAll(repository.findDeposits(rangeFrom, rangeTo, userId, txn, qBlank, like));
    }
    if (include(txn, WITHDRAWAL_CODES)) {
      rows.addAll(repository.findWithdrawals(rangeFrom, rangeTo, userId, txn, qBlank, like));
    }
    if (include(txn, TRANSFER_CODES)) {
      rows.addAll(repository.findTransfers(rangeFrom, rangeTo, userId, txn, qBlank, like));
    }
    if (include(txn, INCOME_CODES)) {
      rows.addAll(repository.findIncomes(rangeFrom, rangeTo, userId, txn, qBlank, like));
    }
    if (include(txn, EXPENSE_CODES)) {
      rows.addAll(repository.findExpenses(rangeFrom, rangeTo, userId, txn, qBlank, like));
    }
    if (include(txn, KAS_KASANAH_CODES)) {
      rows.addAll(repository.findKasKasanah(rangeFrom, rangeTo, userId, txn, qBlank, like));
    }
    if (include(txn, LEDGER_LOKAL_CODES)) {
      rows.addAll(repository.findLedgerLokal(rangeFrom, rangeTo, userId, txn, qBlank, like));
    }
    if (include(txn, REVERSAL_CODES)) {
      rows.addAll(repository.findReversals(rangeFrom, rangeTo, userId, txn, qBlank, like));
    }

    Map<Long, String> otorUsernameByRequestId = loadOtorUsernames(rows);
    Map<String, String> cabangByKode =
        cabangTagByKodeTransaksi(rangeFrom, rangeTo, cabangFilter, mlScope);

    List<LaporanTransaksiListItemResponse> items =
        rows.stream()
            .filter(row -> cabangByKode.containsKey(row.kodeTransaksi()))
            .map(row -> toItem(row, otorUsernameByRequestId, cabangByKode.get(row.kodeTransaksi())))
            .sorted(
                Comparator.comparing(
                        LaporanTransaksiListItemResponse::waktu,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(
                        LaporanTransaksiListItemResponse::tanggalBisnis,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(
                        LaporanTransaksiListItemResponse::kodeTransaksi,
                        Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();

    return new LaporanTransaksiListResponse(tanggalSistem, rangeFrom, rangeTo, items);
  }

  /**
   * Layer 2: detail No. Transaksi by {@code kodeTransaksi} + lines COA dari journal terkait. 404 jika
   * tidak ada / bukan cakupan laporan / status di luar POSTED|REVERSED (reversal: POSTED saja).
   */
  @Transactional(readOnly = true)
  public LaporanTransaksiDetailResponse detail(String kodeTransaksi) {
    String kode = blankToNull(kodeTransaksi);
    if (kode == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode transaksi wajib diisi.");
    }

    ResolvedTrx trx =
        resolveByKode(kode)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Transaksi tidak ditemukan atau di luar cakupan laporan."));

    LocalDate tanggalSistem = systemDateService.current();

    UserAccount user =
        trx.userId() == null ? null : userAccountRepository.findById(trx.userId()).orElse(null);

    LoanContext loanCtx = resolveLoanContext(trx.loanContractId());
    LoanContext loanCtxTujuan = resolveLoanContext(trx.loanContractIdTujuan());

    CoaSnapshot debit = coaSnapshot(trx.coaDebitId());
    CoaSnapshot credit = coaSnapshot(trx.coaCreditId());

    String kodeReversal = null;
    if ("REVERSED".equals(trx.status()) && trx.journalSourceType() != null && trx.id() != null) {
      kodeReversal =
          reversalRepository
              .findFirstBySourceTableAndSourceIdAndStatusOrderByIdDesc(
                  trx.journalSourceType(), trx.id(), TransaksiReversal.STATUS_POSTED)
              .map(TransaksiReversal::getKodeTransaksi)
              .orElse(null);
    }

    JournalEntry journal =
        journalEntryRepository
            .findFirstBySourceTypeAndSourceIdOrderByIdAsc(trx.journalSourceType(), trx.id())
            .orElse(null);

    boolean journalMissing = journal == null;
    List<LaporanTransaksiJournalLineResponse> lines = List.of();
    Long journalEntryId = null;
    LocalDate journalBusinessDate = null;
    String journalEventType = null;
    Long journalCreatedByUserId = null;
    String journalCreatedByUsername = null;
    Long journalAuthorizedByUserId = null;
    String journalAuthorizedByUsername = null;
    String keteranganSistem = null;
    String keteranganUser = null;
    String peringatan = null;

    if (journal != null) {
      journalEntryId = journal.getId();
      journalBusinessDate = journal.getBusinessDate();
      journalEventType = journal.getEventType();
      keteranganSistem = journal.getKeterangan();
      keteranganUser = journal.getKeteranganUser();
      lines = toJournalLines(journal.getId());
      journalCreatedByUserId = journal.getCreatedByUserId();
      journalAuthorizedByUserId = journal.getAuthorizedByUserId();
      Map<Long, String> usernameById =
          loadUsernames(journalCreatedByUserId, journalAuthorizedByUserId);
      journalCreatedByUsername =
          JurnalAttributionHelper.createdByUsername(journalCreatedByUserId, usernameById);
      journalAuthorizedByUsername =
          JurnalAttributionHelper.authorizedByUsername(
              journalCreatedByUserId, journalAuthorizedByUserId, usernameById);
    } else {
      peringatan = PERINGATAN_JURNAL_HILANG;
    }

    // Reversal tidak punya kolom tanggal di entitas — pakai businessDate jurnal.
    LocalDate tanggal = trx.tanggal() != null ? trx.tanggal() : journalBusinessDate;

    return new LaporanTransaksiDetailResponse(
        tanggalSistem,
        trx.kodeTransaksi(),
        trx.txnCode(),
        TransaksiTxnCodes.labelOf(trx.txnCode()),
        trx.status(),
        tanggal,
        trx.waktu(),
        trx.metode(),
        trx.channel(),
        trx.jenis(),
        trx.userId(),
        user != null ? user.getUsername() : null,
        user != null ? user.getFullName() : null,
        loanCtx.debiturId(),
        loanCtx.cif(),
        loanCtx.namaNasabah(),
        trx.norek() != null ? trx.norek() : loanCtx.norek(),
        trx.norekTujuan(),
        trx.loanContractId(),
        trx.loanContractIdTujuan(),
        loanCtx.noKontrak(),
        loanCtxTujuan.noKontrak(),
        trx.nominal(),
        trx.keterangan(),
        keteranganSistem,
        keteranganUser,
        debit.id(),
        debit.kode(),
        debit.nama(),
        credit.id(),
        credit.kode(),
        credit.nama(),
        trx.sourceTable(),
        trx.sourceId(),
        trx.sourceTxnCode(),
        trx.kodeTransaksiAsal(),
        kodeReversal,
        journalEntryId,
        journalBusinessDate,
        journalEventType,
        journalCreatedByUserId,
        journalCreatedByUsername,
        journalAuthorizedByUserId,
        journalAuthorizedByUsername,
        journalMissing,
        peringatan,
        lines);
  }

  private Map<Long, String> loadUsernames(Long createdByUserId, Long authorizedByUserId) {
    Set<Long> ids = new HashSet<>();
    if (createdByUserId != null) {
      ids.add(createdByUserId);
    }
    if (authorizedByUserId != null) {
      ids.add(authorizedByUserId);
    }
    if (ids.isEmpty()) {
      return Map.of();
    }
    Map<Long, String> out = new HashMap<>();
    for (UserAccount u : userAccountRepository.findAllById(ids)) {
      if (u.getId() != null && u.getUsername() != null && !u.getUsername().isBlank()) {
        out.put(u.getId(), u.getUsername().trim());
      }
    }
    return out;
  }

  private List<LaporanTransaksiJournalLineResponse> toJournalLines(Long journalEntryId) {
    List<JournalLine> raw =
        journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(journalEntryId);
    List<LaporanTransaksiJournalLineResponse> out = new ArrayList<>(raw.size());
    for (JournalLine ln : raw) {
      ChartOfAccount c = coaRepository.findById(ln.getCoaId()).orElse(null);
      out.add(
          new LaporanTransaksiJournalLineResponse(
              ln.getLineNo(),
              c != null ? c.getKode() : null,
              c != null ? c.getNama() : null,
              ln.getSide(),
              ln.getNominal(),
              ln.getKeteranganSistem(),
              ln.getKeteranganUser(),
              ln.getKodeCabang()));
    }
    return out;
  }

  private java.util.Optional<ResolvedTrx> resolveByKode(String kode) {
    var deposit = depositRepository.findByKodeTransaksi(kode);
    if (deposit.isPresent()) {
      TransaksiDeposit t = deposit.get();
      if (!DETAIL_STATUSES_TRX.contains(t.getStatus())) {
        return java.util.Optional.empty();
      }
      return java.util.Optional.of(
          new ResolvedTrx(
              t.getId(),
              JournalEventTypes.SRC_TRANSAKSI_DEPOSIT,
              t.getKodeTransaksi(),
              t.getTxnCode(),
              t.getStatus(),
              t.getTanggalSetor(),
              t.getCreatedAt(),
              t.getUserTransaksiId(),
              t.getNominal(),
              t.getKeterangan(),
              t.getMetode(),
              null,
              null,
              t.getLoanContractId(),
              null,
              t.getNomorRekeningKredit(),
              null,
              t.getCoaDebitId(),
              t.getCoaCreditId(),
              null,
              null,
              null,
              null));
    }

    var withdrawal = withdrawalRepository.findByKodeTransaksi(kode);
    if (withdrawal.isPresent()) {
      TransaksiWithdrawal t = withdrawal.get();
      if (!DETAIL_STATUSES_TRX.contains(t.getStatus())) {
        return java.util.Optional.empty();
      }
      return java.util.Optional.of(
          new ResolvedTrx(
              t.getId(),
              JournalEventTypes.SRC_TRANSAKSI_WITHDRAWAL,
              t.getKodeTransaksi(),
              t.getTxnCode(),
              t.getStatus(),
              t.getTanggalTarik(),
              t.getCreatedAt(),
              t.getUserTransaksiId(),
              t.getNominal(),
              t.getKeterangan(),
              t.getMetode(),
              null,
              null,
              t.getLoanContractId(),
              null,
              t.getNomorRekeningKredit(),
              null,
              t.getCoaDebitId(),
              t.getCoaCreditId(),
              null,
              null,
              null,
              null));
    }

    var transfer = transferRepository.findByKodeTransaksi(kode);
    if (transfer.isPresent()) {
      TransaksiTransfer t = transfer.get();
      if (!DETAIL_STATUSES_TRX.contains(t.getStatus())) {
        return java.util.Optional.empty();
      }
      return java.util.Optional.of(
          new ResolvedTrx(
              t.getId(),
              JournalEventTypes.SRC_TRANSAKSI_TRANSFER,
              t.getKodeTransaksi(),
              t.getTxnCode(),
              t.getStatus(),
              t.getTanggalTransfer(),
              t.getCreatedAt(),
              t.getUserTransaksiId(),
              t.getNominal(),
              t.getKeterangan(),
              null,
              null,
              null,
              t.getLoanContractIdSumber(),
              t.getLoanContractIdTujuan(),
              t.getNomorRekeningSumber(),
              t.getNomorRekeningTujuan(),
              null,
              null,
              null,
              null,
              null,
              null));
    }

    var income = incomeRepository.findByKodeTransaksi(kode);
    if (income.isPresent()) {
      TransaksiIncome t = income.get();
      if (!DETAIL_STATUSES_TRX.contains(t.getStatus())) {
        return java.util.Optional.empty();
      }
      return java.util.Optional.of(
          new ResolvedTrx(
              t.getId(),
              JournalEventTypes.SRC_TRANSAKSI_INCOME,
              t.getKodeTransaksi(),
              t.getTxnCode(),
              t.getStatus(),
              t.getTanggalTransaksi(),
              t.getCreatedAt(),
              t.getUserTransaksiId(),
              t.getNominal(),
              t.getKeterangan(),
              null,
              t.getChannel(),
              null,
              t.getLoanContractId(),
              null,
              t.getNomorRekeningKredit(),
              null,
              t.getCoaDebitId(),
              t.getCoaCreditId(),
              null,
              null,
              null,
              null));
    }

    var expense = expenseRepository.findByKodeTransaksi(kode);
    if (expense.isPresent()) {
      TransaksiExpense t = expense.get();
      if (!DETAIL_STATUSES_TRX.contains(t.getStatus())) {
        return java.util.Optional.empty();
      }
      return java.util.Optional.of(
          new ResolvedTrx(
              t.getId(),
              JournalEventTypes.SRC_TRANSAKSI_EXPENSE,
              t.getKodeTransaksi(),
              t.getTxnCode(),
              t.getStatus(),
              t.getTanggalTransaksi(),
              t.getCreatedAt(),
              t.getUserTransaksiId(),
              t.getNominal(),
              t.getKeterangan(),
              null,
              t.getChannel(),
              null,
              t.getLoanContractId(),
              null,
              t.getNomorRekeningKredit(),
              null,
              t.getCoaDebitId(),
              t.getCoaCreditId(),
              null,
              null,
              null,
              null));
    }

    var kas = kasKasanahRepository.findByKodeTransaksi(kode);
    if (kas.isPresent()) {
      TransaksiKasKasanah t = kas.get();
      if (!DETAIL_STATUSES_TRX.contains(t.getStatus())) {
        return java.util.Optional.empty();
      }
      return java.util.Optional.of(
          new ResolvedTrx(
              t.getId(),
              JournalEventTypes.SRC_TRANSAKSI_KAS_KASANAH,
              t.getKodeTransaksi(),
              t.getTxnCode(),
              t.getStatus(),
              t.getTanggalTransaksi(),
              t.getCreatedAt(),
              t.getUserTransaksiId(),
              t.getNominal(),
              t.getKeterangan(),
              null,
              null,
              t.getJenis(),
              null,
              null,
              null,
              null,
              t.getCoaDebitId(),
              t.getCoaCreditId(),
              null,
              null,
              null,
              null));
    }

    var ledger = ledgerLokalRepository.findByKodeTransaksi(kode);
    if (ledger.isPresent()) {
      TransaksiLedgerLokal t = ledger.get();
      if (!DETAIL_STATUSES_TRX.contains(t.getStatus())) {
        return java.util.Optional.empty();
      }
      // Phase 2 temporary: first Debet/Kredit line for 1:1-shaped detail fields.
      // Phase 4 / laporan polish can expose full lines.
      List<TransaksiLedgerLokalLine> lines =
          ledgerLokalLineRepository.findByLedgerIdOrderByLineNoAsc(t.getId());
      Long firstDebit =
          lines.stream()
              .filter(x -> TransaksiLedgerLokalLine.SIDE_DEBET.equals(x.getSide()))
              .map(TransaksiLedgerLokalLine::getCoaId)
              .findFirst()
              .orElse(null);
      Long firstCredit =
          lines.stream()
              .filter(x -> TransaksiLedgerLokalLine.SIDE_KREDIT.equals(x.getSide()))
              .map(TransaksiLedgerLokalLine::getCoaId)
              .findFirst()
              .orElse(null);
      String ket = lines.isEmpty() ? null : lines.get(0).getKeterangan();
      return java.util.Optional.of(
          new ResolvedTrx(
              t.getId(),
              JournalEventTypes.SRC_TRANSAKSI_LEDGER_LOKAL,
              t.getKodeTransaksi(),
              t.getTxnCode(),
              t.getStatus(),
              t.getTanggalTransaksi(),
              t.getCreatedAt(),
              t.getUserTransaksiId(),
              t.getNominal(),
              ket,
              null,
              null,
              null,
              null,
              null,
              null,
              null,
              firstDebit,
              firstCredit,
              null,
              null,
              null,
              null));
    }

    var reversal = reversalRepository.findByKodeTransaksi(kode);
    if (reversal.isPresent()) {
      TransaksiReversal t = reversal.get();
      // Laporan hanya menampilkan reversal yang sudah POSTED
      if (!TransaksiReversal.STATUS_POSTED.equals(t.getStatus())) {
        return java.util.Optional.empty();
      }
      return java.util.Optional.of(
          new ResolvedTrx(
              t.getId(),
              JournalEventTypes.SRC_TRANSAKSI_REVERSAL,
              t.getKodeTransaksi(),
              t.getTxnCode(),
              t.getStatus(),
              null,
              t.getCreatedAt(),
              t.getUserPengajuId(),
              t.getNominal(),
              t.getAlasan(),
              null,
              null,
              null,
              t.getLoanContractId(),
              null,
              null,
              null,
              t.getCoaDebitId(),
              t.getCoaCreditId(),
              t.getSourceTable(),
              t.getSourceId(),
              t.getSourceTxnCode(),
              t.getSourceKodeTransaksi()));
    }

    return java.util.Optional.empty();
  }

  private LoanContext resolveLoanContext(Long loanContractId) {
    if (loanContractId == null) {
      return LoanContext.EMPTY;
    }
    LoanContract loan = loanContractRepository.findById(loanContractId).orElse(null);
    if (loan == null) {
      return new LoanContext(null, null, null, null, loanContractId, null);
    }
    Debitur d =
        loan.getDebtorId() == null
            ? null
            : debiturRepository.findById(loan.getDebtorId()).orElse(null);
    return new LoanContext(
        d != null ? d.getId() : null,
        d != null ? d.getCif() : null,
        d != null ? d.getNamaLengkap() : null,
        loan.getNomorRekeningKredit(),
        loanContractId,
        loan.getNomorKontrak());
  }

  private CoaSnapshot coaSnapshot(Long coaId) {
    if (coaId == null) {
      return CoaSnapshot.EMPTY;
    }
    ChartOfAccount c = coaRepository.findById(coaId).orElse(null);
    if (c == null) {
      return new CoaSnapshot(coaId, null, null);
    }
    return new CoaSnapshot(coaId, c.getKode(), c.getNama());
  }

  private Map<Long, String> loadOtorUsernames(List<LaporanTransaksiListRow> rows) {
    Set<Long> requestIds = new HashSet<>();
    for (LaporanTransaksiListRow row : rows) {
      if (row.otorisasiRequestId() != null) {
        requestIds.add(row.otorisasiRequestId());
      }
    }
    if (requestIds.isEmpty()) {
      return Map.of();
    }
    Map<Long, Long> otorUserIdByRequest =
        authorizedByResolver.resolveAuthorizedByUserIds(requestIds);
    if (otorUserIdByRequest.isEmpty()) {
      return Map.of();
    }
    Set<Long> userIds = new HashSet<>(otorUserIdByRequest.values());
    Map<Long, String> usernameById = new HashMap<>();
    for (UserAccount u : userAccountRepository.findAllById(userIds)) {
      if (u.getId() != null && u.getUsername() != null && !u.getUsername().isBlank()) {
        usernameById.put(u.getId(), u.getUsername().trim());
      }
    }
    Map<Long, String> out = new HashMap<>();
    for (Map.Entry<Long, Long> e : otorUserIdByRequest.entrySet()) {
      String username = usernameById.get(e.getValue());
      out.put(
          e.getKey(),
          username == null || username.isBlank()
              ? JurnalAttributionHelper.OTOR_NONE
              : username);
    }
    return out;
  }

  private Map<String, String> cabangTagByKodeTransaksi(
      LocalDate from, LocalDate to, String cabangFilter, List<String> mlScope) {
    List<JournalEntryResponse> journals =
        jurnalQueryService.list(from, to, cabangFilter, mlScope);
    Map<String, String> out = new HashMap<>();
    for (JournalEntryResponse e : journals) {
      if (e.kodeTransaksi() == null || e.kodeTransaksi().isBlank()) {
        continue;
      }
      String kode = e.kodeTransaksi().trim();
      for (JournalLineResponse ln : e.lines()) {
        String tag = ln.kodeCabang() == null ? "" : ln.kodeCabang().trim();
        if (!tag.isEmpty()) {
          out.putIfAbsent(kode, tag);
          break;
        }
      }
    }
    return out;
  }

  private LaporanTransaksiListItemResponse toItem(
      LaporanTransaksiListRow row,
      Map<Long, String> otorUsernameByRequestId,
      String kodeCabang) {
    String otorUsername = JurnalAttributionHelper.OTOR_NONE;
    if (row.userId() != null && row.otorisasiRequestId() != null) {
      String resolved = otorUsernameByRequestId.get(row.otorisasiRequestId());
      if (resolved != null && !resolved.isBlank()) {
        otorUsername = resolved;
      }
    }
    return new LaporanTransaksiListItemResponse(
        row.kodeTransaksi(),
        row.waktu(),
        row.tanggalBisnis(),
        row.userId(),
        row.userUsername(),
        row.userNama(),
        otorUsername,
        row.txnCode(),
        TransaksiTxnCodes.labelOf(row.txnCode()),
        row.keterangan(),
        row.nominal(),
        row.status(),
        row.cif(),
        row.namaNasabah(),
        row.norek(),
        kodeCabang);
  }

  /** {@code txnCode} null → semua sumber; else hanya tabel yang bisa memuat kode itu. */
  private static boolean include(String txnCode, Set<String> codes) {
    return txnCode == null || codes.contains(txnCode);
  }

  private static String blankToNull(String s) {
    if (s == null) {
      return null;
    }
    String t = s.trim();
    return t.isEmpty() ? null : t;
  }

  private record ResolvedTrx(
      Long id,
      String journalSourceType,
      String kodeTransaksi,
      String txnCode,
      String status,
      LocalDate tanggal,
      Instant waktu,
      Long userId,
      BigDecimal nominal,
      String keterangan,
      String metode,
      String channel,
      String jenis,
      Long loanContractId,
      Long loanContractIdTujuan,
      String norek,
      String norekTujuan,
      Long coaDebitId,
      Long coaCreditId,
      String sourceTable,
      Long sourceId,
      String sourceTxnCode,
      String kodeTransaksiAsal) {}

  private record LoanContext(
      Long debiturId,
      String cif,
      String namaNasabah,
      String norek,
      Long loanContractId,
      String noKontrak) {
    static final LoanContext EMPTY = new LoanContext(null, null, null, null, null, null);
  }

  private record CoaSnapshot(Long id, String kode, String nama) {
    static final CoaSnapshot EMPTY = new CoaSnapshot(null, null, null);
  }
}
