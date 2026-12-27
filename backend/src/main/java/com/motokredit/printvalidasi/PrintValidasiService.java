package com.motokredit.printvalidasi;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.loan.domain.ActivationStubJournal;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ActivationStubJournalRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.otorisasi.service.OtorisasiAuthorizedByResolver;
import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;
import com.motokredit.pembukuan.bdd.domain.TransaksiBdd;
import com.motokredit.pembukuan.bdd.repo.TransaksiBddRepository;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventaris;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisRepository;
import com.motokredit.pembukuan.persediaan.domain.PersediaanConvertJejak;
import com.motokredit.pembukuan.persediaan.domain.PersediaanJenis;
import com.motokredit.pembukuan.persediaan.domain.PersediaanMutasiJejak;
import com.motokredit.pembukuan.persediaan.domain.PersediaanPengkinianJejak;
import com.motokredit.pembukuan.persediaan.domain.PersediaanStatus;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import com.motokredit.pembukuan.persediaan.repo.PersediaanConvertJejakRepository;
import com.motokredit.pembukuan.persediaan.repo.PersediaanMutasiJejakRepository;
import com.motokredit.pembukuan.persediaan.repo.PersediaanPengkinianJejakRepository;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanRepository;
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
import com.motokredit.transaksi.service.TransaksiNoBuktiHelper;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Menyusun header cetak validasi. Return {@code null} jika jurnal belum terposting atau data header
 * tidak lengkap. Fase berikutnya menambah cabang jenis di {@link #resolvePosted(String, Long)}.
 */
@Service
public class PrintValidasiService {

  static final String OTOR_KOSONG = "-";
  static final String JENIS_LABEL_PELUNASAN = "Pelunasan Dipercepat";
  static final String JENIS_LABEL_DROPPING = "Dropping";
  static final String JENIS_LABEL_INVENTARIS = "Inventaris";
  static final String JENIS_LABEL_INVENTARIS_PENYELESAIAN = "Penyelesaian Inventaris";
  static final String JENIS_LABEL_BDD = "BDD";
  static final String JENIS_LABEL_PERSEDIAAN = "Persediaan";
  static final String JENIS_LABEL_PERSEDIAAN_PENGKINIAN = "Pengkinian Persediaan";
  static final String JENIS_LABEL_PERSEDIAAN_CONVERT = "Convert Persediaan";
  static final String JENIS_LABEL_PERSEDIAAN_TAMBAH = "Tambah Persediaan";
  static final String JENIS_LABEL_PERSEDIAAN_JUAL = "Jual Persediaan";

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
  private final UserAccountRepository userAccountRepository;
  private final LoanContractRepository loanContractRepository;
  private final DebiturRepository debiturRepository;
  private final OtorisasiAuthorizedByResolver authorizedByResolver;
  private final ActivationStubJournalRepository activationStubJournalRepository;
  private final PersediaanPengkinianJejakRepository persediaanPengkinianJejakRepository;
  private final PersediaanMutasiJejakRepository persediaanMutasiJejakRepository;
  private final PersediaanConvertJejakRepository persediaanConvertJejakRepository;
  private final TransaksiPersediaanRepository persediaanRepository;
  private final TransaksiEarlyPayoffRepository earlyPayoffRepository;
  private final TransaksiInventarisRepository inventarisRepository;
  private final TransaksiBddRepository bddRepository;

  public PrintValidasiService(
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
      UserAccountRepository userAccountRepository,
      LoanContractRepository loanContractRepository,
      DebiturRepository debiturRepository,
      OtorisasiAuthorizedByResolver authorizedByResolver,
      ActivationStubJournalRepository activationStubJournalRepository,
      PersediaanPengkinianJejakRepository persediaanPengkinianJejakRepository,
      PersediaanMutasiJejakRepository persediaanMutasiJejakRepository,
      PersediaanConvertJejakRepository persediaanConvertJejakRepository,
      TransaksiPersediaanRepository persediaanRepository,
      TransaksiEarlyPayoffRepository earlyPayoffRepository,
      TransaksiInventarisRepository inventarisRepository,
      TransaksiBddRepository bddRepository) {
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
    this.userAccountRepository = userAccountRepository;
    this.loanContractRepository = loanContractRepository;
    this.debiturRepository = debiturRepository;
    this.authorizedByResolver = authorizedByResolver;
    this.activationStubJournalRepository = activationStubJournalRepository;
    this.persediaanPengkinianJejakRepository = persediaanPengkinianJejakRepository;
    this.persediaanMutasiJejakRepository = persediaanMutasiJejakRepository;
    this.persediaanConvertJejakRepository = persediaanConvertJejakRepository;
    this.persediaanRepository = persediaanRepository;
    this.earlyPayoffRepository = earlyPayoffRepository;
    this.inventarisRepository = inventarisRepository;
    this.bddRepository = bddRepository;
  }

  /**
   * Dispatch resolver. Jenis yang belum diimplementasi mengembalikan {@code null}.
   *
   * @param jenis {@link PrintValidasiJenis}
   * @param sourceId id sumber peristiwa (setoran = id deposit)
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolvePosted(String jenis, Long sourceId) {
    if (jenis == null || sourceId == null) {
      return null;
    }
    if (PrintValidasiJenis.SETORAN.equals(jenis)) {
      return resolveSetoranPosted(sourceId);
    }
    if (PrintValidasiJenis.PENARIKAN.equals(jenis)) {
      return resolvePenarikanPosted(sourceId);
    }
    if (PrintValidasiJenis.PEMINDAHBUKUAN.equals(jenis)) {
      return resolvePemindahbukuanPosted(sourceId);
    }
    if (PrintValidasiJenis.PENDAPATAN.equals(jenis)) {
      return resolvePendapatanPosted(sourceId);
    }
    if (PrintValidasiJenis.BIAYA.equals(jenis)) {
      return resolveBiayaPosted(sourceId);
    }
    if (PrintValidasiJenis.KAS_KASANAH.equals(jenis)) {
      return resolveKasKasanahPosted(sourceId);
    }
    if (PrintValidasiJenis.LEDGER_LOKAL.equals(jenis)) {
      return resolveLedgerLokalPosted(sourceId);
    }
    if (PrintValidasiJenis.REVERSAL.equals(jenis)) {
      return resolveReversalPosted(sourceId);
    }
    if (PrintValidasiJenis.PELUNASAN.equals(jenis)) {
      return resolvePelunasanPosted(sourceId);
    }
    if (PrintValidasiJenis.DROPPING.equals(jenis)) {
      return resolveDroppingPosted(sourceId);
    }
    if (PrintValidasiJenis.INVENTARIS.equals(jenis)) {
      return resolveInventarisPosted(sourceId);
    }
    if (PrintValidasiJenis.INVENTARIS_PENYELESAIAN.equals(jenis)) {
      return resolveInventarisPenyelesaianPosted(sourceId);
    }
    if (PrintValidasiJenis.BDD.equals(jenis)) {
      return resolveBddPosted(sourceId);
    }
    if (PrintValidasiJenis.PERSEDIAAN.equals(jenis)) {
      return resolvePersediaanCreatePosted(sourceId);
    }
    if (PrintValidasiJenis.PERSEDIAAN_PENGKINIAN.equals(jenis)) {
      return resolvePersediaanPengkinianPosted(sourceId);
    }
    if (PrintValidasiJenis.PERSEDIAAN_CONVERT.equals(jenis)) {
      return resolvePersediaanConvertPosted(sourceId);
    }
    if (PrintValidasiJenis.PERSEDIAAN_MUTASI.equals(jenis)) {
      return resolvePersediaanMutasiPosted(sourceId);
    }
    return null;
  }

  /**
   * Header cetak setelah SETUJU otorisasi jarak jauh. Lookup sumber dari request yang baru
   * diposting. Return {@code null} jika jenis tidak memposting jurnal, jurnal belum ada, atau
   * header tidak lengkap.
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolvePostedFromOtorisasi(
      String otorJenis,
      Long requestId,
      Long loanContractId,
      Long persediaanId,
      boolean persediaanConvert,
      boolean persediaanMutasi) {
    if (otorJenis == null || requestId == null) {
      return null;
    }
    if (HakOtorisasiCodes.PENGKINIAN_DATA.equals(otorJenis)) {
      return null;
    }
    if (HakOtorisasiCodes.DROPPING_KREDIT.equals(otorJenis)) {
      return resolveDroppingPosted(loanContractId);
    }
    if (HakOtorisasiCodes.OTOR_REVERSAL.equals(otorJenis)) {
      return reversalRepository
          .findByOtorisasiRequestId(requestId)
          .map(row -> resolveReversalPosted(row.getId()))
          .orElse(null);
    }
    if (HakOtorisasiCodes.OTOR_PELUNASAN_DIPERCEPAT.equals(otorJenis)) {
      return earlyPayoffRepository
          .findByOtorisasiRequestId(requestId)
          .map(row -> resolvePelunasanPosted(row.getId()))
          .orElse(null);
    }
    if (HakOtorisasiCodes.OTOR_PERSEDIAAN.equals(otorJenis)) {
      return resolvePersediaanFromOtorisasi(persediaanId, persediaanConvert, persediaanMutasi);
    }
    if (HakOtorisasiCodes.OTOR_TRANSAKSI.equals(otorJenis)) {
      return resolveOtorTransaksiFromRequest(requestId);
    }
    return null;
  }

  private PrintValidasiHeader resolvePersediaanFromOtorisasi(
      Long persediaanId, boolean convert, boolean mutasi) {
    if (persediaanId == null) {
      return null;
    }
    if (convert) {
      return resolvePersediaanConvertPosted(persediaanId);
    }
    if (mutasi) {
      return resolvePersediaanMutasiPosted(persediaanId);
    }
    if (!pengkinianHasPostedJournal(persediaanId)) {
      return null;
    }
    return resolvePersediaanPengkinianPosted(persediaanId);
  }

  private PrintValidasiHeader resolveOtorTransaksiFromRequest(Long requestId) {
    var deposit = depositRepository.findByOtorisasiRequestId(requestId);
    if (deposit.isPresent()) {
      return resolveSetoranPosted(deposit.get().getId());
    }
    var withdrawal = withdrawalRepository.findByOtorisasiRequestId(requestId);
    if (withdrawal.isPresent()) {
      return resolvePenarikanPosted(withdrawal.get().getId());
    }
    var transfer = transferRepository.findByOtorisasiRequestId(requestId);
    if (transfer.isPresent()) {
      return resolvePemindahbukuanPosted(transfer.get().getId());
    }
    var income = incomeRepository.findByOtorisasiRequestId(requestId);
    if (income.isPresent()) {
      return resolvePendapatanPosted(income.get().getId());
    }
    var expense = expenseRepository.findByOtorisasiRequestId(requestId);
    if (expense.isPresent()) {
      return resolveBiayaPosted(expense.get().getId());
    }
    var kas = kasKasanahRepository.findByOtorisasiRequestId(requestId);
    if (kas.isPresent()) {
      return resolveKasKasanahPosted(kas.get().getId());
    }
    var ledger = ledgerLokalRepository.findByOtorisasiRequestId(requestId);
    if (ledger.isPresent()) {
      return resolveLedgerLokalPosted(ledger.get().getId());
    }
    var inventaris = inventarisRepository.findByOtorisasiRequestId(requestId);
    if (inventaris.isPresent()) {
      return resolveInventarisPosted(inventaris.get().getId());
    }
    var bdd = bddRepository.findByOtorisasiRequestId(requestId);
    if (bdd.isPresent()) {
      return resolveBddPosted(bdd.get().getId());
    }
    return null;
  }

  /**
   * Header setoran POSTED. No. Transaksi = {@code kodeTransaksi} 16 digit. Return {@code null} jika
   * deposit belum POSTED atau belum ada jurnal terkait.
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolveSetoranPosted(Long depositId) {
    if (depositId == null) {
      return null;
    }
    TransaksiDeposit deposit = depositRepository.findById(depositId).orElse(null);
    if (deposit == null) {
      return null;
    }
    if (!TransaksiDeposit.STATUS_POSTED.equals(deposit.getStatus())) {
      return null;
    }
    String kode = trimToNull(deposit.getKodeTransaksi());
    if (kode == null) {
      return null;
    }
    List<JournalEntry> journals =
        journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_TRANSAKSI_DEPOSIT, deposit.getId());
    if (journals == null || journals.isEmpty()) {
      return null;
    }
    JournalEntry journal = journals.get(0);
    if (journal == null) {
      return null;
    }

    String txnCode = trimToNull(deposit.getTxnCode());
    if (txnCode == null) {
      txnCode =
          TransaksiDeposit.METODE_TUNAI.equals(deposit.getMetode())
              ? TransaksiTxnCodes.SETORAN_TUNAI
              : TransaksiTxnCodes.SETORAN_NON_TUNAI;
    }

    Long userId =
        journal.getCreatedByUserId() != null
            ? journal.getCreatedByUserId()
            : deposit.getUserTransaksiId();
    Long otorId = journal.getAuthorizedByUserId();
    if (otorId == null) {
      otorId = authorizedByResolver.resolveAuthorizedByUserId(deposit.getOtorisasiRequestId());
    }

    return new PrintValidasiHeader(
        kode,
        TransaksiTxnCodes.labelOf(txnCode),
        journal.getBusinessDate() != null ? journal.getBusinessDate() : deposit.getTanggalSetor(),
        journal.getCreatedAt() != null ? journal.getCreatedAt() : deposit.getCreatedAt(),
        deposit.getNominal(),
        baris2Setoran(deposit),
        usernameOrDash(userId),
        otorId == null ? OTOR_KOSONG : usernameOrDash(otorId));
  }

  /**
   * Header penarikan POSTED. No. Transaksi = {@code kodeTransaksi} 16 digit. Return {@code null}
   * jika withdrawal belum POSTED atau belum ada jurnal terkait.
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolvePenarikanPosted(Long withdrawalId) {
    if (withdrawalId == null) {
      return null;
    }
    TransaksiWithdrawal withdrawal = withdrawalRepository.findById(withdrawalId).orElse(null);
    if (withdrawal == null) {
      return null;
    }
    if (!TransaksiWithdrawal.STATUS_POSTED.equals(withdrawal.getStatus())) {
      return null;
    }
    String kode = trimToNull(withdrawal.getKodeTransaksi());
    if (kode == null) {
      return null;
    }
    JournalEntry journal =
        firstJournal(JournalEventTypes.SRC_TRANSAKSI_WITHDRAWAL, withdrawal.getId());
    if (journal == null) {
      return null;
    }

    String txnCode = trimToNull(withdrawal.getTxnCode());
    if (txnCode == null) {
      txnCode =
          TransaksiWithdrawal.METODE_TUNAI.equals(withdrawal.getMetode())
              ? TransaksiTxnCodes.PENARIKAN_TUNAI
              : TransaksiTxnCodes.PENARIKAN_NON_TUNAI;
    }

    Long userId =
        journal.getCreatedByUserId() != null
            ? journal.getCreatedByUserId()
            : withdrawal.getUserTransaksiId();
    Long otorId = journal.getAuthorizedByUserId();
    if (otorId == null) {
      otorId = authorizedByResolver.resolveAuthorizedByUserId(withdrawal.getOtorisasiRequestId());
    }

    return new PrintValidasiHeader(
        kode,
        TransaksiTxnCodes.labelOf(txnCode),
        journal.getBusinessDate() != null ? journal.getBusinessDate() : withdrawal.getTanggalTarik(),
        journal.getCreatedAt() != null ? journal.getCreatedAt() : withdrawal.getCreatedAt(),
        withdrawal.getNominal(),
        baris2NorekNama(withdrawal.getLoanContractId(), withdrawal.getNomorRekeningKredit()),
        usernameOrDash(userId),
        otorId == null ? OTOR_KOSONG : usernameOrDash(otorId));
  }

  /**
   * Header pemindahbukuan POSTED. Satu peristiwa bisnis = satu header, meski jurnal lebih dari satu.
   * Return {@code null} jika transfer belum POSTED atau belum ada jurnal terkait.
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolvePemindahbukuanPosted(Long transferId) {
    if (transferId == null) {
      return null;
    }
    TransaksiTransfer transfer = transferRepository.findById(transferId).orElse(null);
    if (transfer == null) {
      return null;
    }
    if (!TransaksiTransfer.STATUS_POSTED.equals(transfer.getStatus())) {
      return null;
    }
    String kode = trimToNull(transfer.getKodeTransaksi());
    if (kode == null) {
      return null;
    }
    JournalEntry journal = firstJournal(JournalEventTypes.SRC_TRANSAKSI_TRANSFER, transfer.getId());
    if (journal == null) {
      return null;
    }

    String txnCode = trimToNull(transfer.getTxnCode());
    if (txnCode == null) {
      txnCode = TransaksiTxnCodes.PEMINDAHBUKUAN;
    }

    Long userId =
        journal.getCreatedByUserId() != null
            ? journal.getCreatedByUserId()
            : transfer.getUserTransaksiId();
    Long otorId = journal.getAuthorizedByUserId();
    if (otorId == null) {
      otorId = authorizedByResolver.resolveAuthorizedByUserId(transfer.getOtorisasiRequestId());
    }

    return new PrintValidasiHeader(
        kode,
        TransaksiTxnCodes.labelOf(txnCode),
        journal.getBusinessDate() != null ? journal.getBusinessDate() : transfer.getTanggalTransfer(),
        journal.getCreatedAt() != null ? journal.getCreatedAt() : transfer.getCreatedAt(),
        transfer.getNominal(),
        baris2Pemindahbukuan(transfer),
        usernameOrDash(userId),
        otorId == null ? OTOR_KOSONG : usernameOrDash(otorId));
  }

  /**
   * Header pendapatan POSTED. No. Transaksi = {@code kodeTransaksi} 16 digit. Return {@code null}
   * jika income belum POSTED atau belum ada jurnal terkait.
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolvePendapatanPosted(Long incomeId) {
    if (incomeId == null) {
      return null;
    }
    TransaksiIncome income = incomeRepository.findById(incomeId).orElse(null);
    if (income == null) {
      return null;
    }
    if (!TransaksiIncome.STATUS_POSTED.equals(income.getStatus())) {
      return null;
    }
    String kode = trimToNull(income.getKodeTransaksi());
    if (kode == null) {
      return null;
    }
    JournalEntry journal = firstJournal(JournalEventTypes.SRC_TRANSAKSI_INCOME, income.getId());
    if (journal == null) {
      return null;
    }

    String txnCode = trimToNull(income.getTxnCode());
    if (txnCode == null) {
      txnCode = txnCodeOfPendapatan(income.getChannel());
    }

    Long userId =
        journal.getCreatedByUserId() != null
            ? journal.getCreatedByUserId()
            : income.getUserTransaksiId();
    Long otorId = journal.getAuthorizedByUserId();
    if (otorId == null) {
      otorId = authorizedByResolver.resolveAuthorizedByUserId(income.getOtorisasiRequestId());
    }

    return new PrintValidasiHeader(
        kode,
        TransaksiTxnCodes.labelOf(txnCode),
        journal.getBusinessDate() != null ? journal.getBusinessDate() : income.getTanggalTransaksi(),
        journal.getCreatedAt() != null ? journal.getCreatedAt() : income.getCreatedAt(),
        income.getNominal(),
        baris2NorekNamaAtauKeterangan(
            income.getLoanContractId(), income.getNomorRekeningKredit(), income.getKeterangan()),
        usernameOrDash(userId),
        otorId == null ? OTOR_KOSONG : usernameOrDash(otorId));
  }

  /**
   * Header biaya POSTED. No. Transaksi = {@code kodeTransaksi} 16 digit. Return {@code null} jika
   * expense belum POSTED atau belum ada jurnal terkait.
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolveBiayaPosted(Long expenseId) {
    if (expenseId == null) {
      return null;
    }
    TransaksiExpense expense = expenseRepository.findById(expenseId).orElse(null);
    if (expense == null) {
      return null;
    }
    if (!TransaksiExpense.STATUS_POSTED.equals(expense.getStatus())) {
      return null;
    }
    String kode = trimToNull(expense.getKodeTransaksi());
    if (kode == null) {
      return null;
    }
    JournalEntry journal = firstJournal(JournalEventTypes.SRC_TRANSAKSI_EXPENSE, expense.getId());
    if (journal == null) {
      return null;
    }

    String txnCode = trimToNull(expense.getTxnCode());
    if (txnCode == null) {
      txnCode = txnCodeOfBiaya(expense.getChannel());
    }

    Long userId =
        journal.getCreatedByUserId() != null
            ? journal.getCreatedByUserId()
            : expense.getUserTransaksiId();
    Long otorId = journal.getAuthorizedByUserId();
    if (otorId == null) {
      otorId = authorizedByResolver.resolveAuthorizedByUserId(expense.getOtorisasiRequestId());
    }

    return new PrintValidasiHeader(
        kode,
        TransaksiTxnCodes.labelOf(txnCode),
        journal.getBusinessDate() != null ? journal.getBusinessDate() : expense.getTanggalTransaksi(),
        journal.getCreatedAt() != null ? journal.getCreatedAt() : expense.getCreatedAt(),
        expense.getNominal(),
        baris2NorekNamaAtauKeterangan(
            expense.getLoanContractId(), expense.getNomorRekeningKredit(), expense.getKeterangan()),
        usernameOrDash(userId),
        otorId == null ? OTOR_KOSONG : usernameOrDash(otorId));
  }

  /**
   * Header Kas Kasanah POSTED. No. Transaksi = kode 16 digit. Baris 2 = keterangan user.
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolveKasKasanahPosted(Long kasKasanahId) {
    if (kasKasanahId == null) {
      return null;
    }
    TransaksiKasKasanah row = kasKasanahRepository.findById(kasKasanahId).orElse(null);
    if (row == null) {
      return null;
    }
    if (!TransaksiKasKasanah.STATUS_POSTED.equals(row.getStatus())) {
      return null;
    }
    String kode = trimToNull(row.getKodeTransaksi());
    if (kode == null) {
      return null;
    }
    JournalEntry journal = firstJournal(JournalEventTypes.SRC_TRANSAKSI_KAS_KASANAH, row.getId());
    if (journal == null) {
      return null;
    }

    String txnCode = trimToNull(row.getTxnCode());
    if (txnCode == null) {
      txnCode =
          TransaksiKasKasanah.JENIS_PENGEMBALIAN.equals(row.getJenis())
              ? TransaksiTxnCodes.KAS_KASANAH_PENGEMBALIAN
              : TransaksiTxnCodes.KAS_KASANAH_PENERIMAAN;
    }

    Long userId =
        journal.getCreatedByUserId() != null
            ? journal.getCreatedByUserId()
            : row.getUserTransaksiId();
    Long otorId = journal.getAuthorizedByUserId();
    if (otorId == null) {
      otorId = authorizedByResolver.resolveAuthorizedByUserId(row.getOtorisasiRequestId());
    }

    return new PrintValidasiHeader(
        kode,
        TransaksiTxnCodes.labelOf(txnCode),
        journal.getBusinessDate() != null ? journal.getBusinessDate() : row.getTanggalTransaksi(),
        journal.getCreatedAt() != null ? journal.getCreatedAt() : row.getCreatedAt(),
        row.getNominal(),
        trimToEmpty(row.getKeterangan()),
        usernameOrDash(userId),
        otorId == null ? OTOR_KOSONG : usernameOrDash(otorId));
  }

  /**
   * Header Ledger Lokal POSTED. Multi-baris / multi-jurnal tetap satu header. Nominal = total
   * jurnal yang dipakai layar (Σ Debet). Baris 2 = keterangan jurnal/user.
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolveLedgerLokalPosted(Long ledgerId) {
    if (ledgerId == null) {
      return null;
    }
    TransaksiLedgerLokal row = ledgerLokalRepository.findById(ledgerId).orElse(null);
    if (row == null) {
      return null;
    }
    if (!TransaksiLedgerLokal.STATUS_POSTED.equals(row.getStatus())) {
      return null;
    }
    String kode = trimToNull(row.getKodeTransaksi());
    if (kode == null) {
      return null;
    }
    JournalEntry journal = firstJournal(JournalEventTypes.SRC_TRANSAKSI_LEDGER_LOKAL, row.getId());
    if (journal == null) {
      return null;
    }

    String txnCode = trimToNull(row.getTxnCode());
    if (txnCode == null) {
      txnCode = TransaksiTxnCodes.LEDGER_LOKAL;
    }

    Long userId =
        journal.getCreatedByUserId() != null
            ? journal.getCreatedByUserId()
            : row.getUserTransaksiId();
    Long otorId = journal.getAuthorizedByUserId();
    if (otorId == null) {
      otorId = authorizedByResolver.resolveAuthorizedByUserId(row.getOtorisasiRequestId());
    }

    return new PrintValidasiHeader(
        kode,
        TransaksiTxnCodes.labelOf(txnCode),
        journal.getBusinessDate() != null ? journal.getBusinessDate() : row.getTanggalTransaksi(),
        journal.getCreatedAt() != null ? journal.getCreatedAt() : row.getCreatedAt(),
        row.getNominal(),
        baris2LedgerLokal(row, journal),
        usernameOrDash(userId),
        otorId == null ? OTOR_KOSONG : usernameOrDash(otorId));
  }

  /**
   * Header Reversal POSTED. Baris 1 = kode 16 digit reversal. Baris 2 = No. Transaksi asal.
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolveReversalPosted(Long reversalId) {
    if (reversalId == null) {
      return null;
    }
    TransaksiReversal row = reversalRepository.findById(reversalId).orElse(null);
    if (row == null) {
      return null;
    }
    if (!TransaksiReversal.STATUS_POSTED.equals(row.getStatus())) {
      return null;
    }
    String kode = trimToNull(row.getKodeTransaksi());
    if (kode == null) {
      return null;
    }
    JournalEntry journal = firstJournal(JournalEventTypes.SRC_TRANSAKSI_REVERSAL, row.getId());
    if (journal == null) {
      return null;
    }

    String txnCode = trimToNull(row.getTxnCode());
    if (txnCode == null) {
      txnCode = TransaksiTxnCodes.REVERSAL;
    }

    Long userId =
        journal.getCreatedByUserId() != null ? journal.getCreatedByUserId() : row.getUserPengajuId();
    Long otorId = journal.getAuthorizedByUserId();
    if (otorId == null) {
      otorId = authorizedByResolver.resolveAuthorizedByUserId(row.getOtorisasiRequestId());
    }

    return new PrintValidasiHeader(
        kode,
        TransaksiTxnCodes.labelOf(txnCode),
        journal.getBusinessDate(),
        journal.getCreatedAt() != null ? journal.getCreatedAt() : row.getCreatedAt(),
        row.getNominal(),
        noTransaksiAsal(row),
        usernameOrDash(userId),
        otorId == null ? OTOR_KOSONG : usernameOrDash(otorId));
  }

  /**
   * Header pelunasan POSTED. Satu peristiwa = satu header, meski jurnal pokok/bunga/penalti/denda
   * plus PPKA/amortisasi lebih dari satu. No. Transaksi = tampilan Laporan Jurnal jurnal komponen
   * pelunasan. Nominal = total pelunasan.
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolvePelunasanPosted(Long earlyPayoffId) {
    if (earlyPayoffId == null) {
      return null;
    }
    TransaksiEarlyPayoff payoff = earlyPayoffRepository.findById(earlyPayoffId).orElse(null);
    if (payoff == null) {
      return null;
    }
    if (!TransaksiEarlyPayoff.STATUS_POSTED.equals(payoff.getStatus())) {
      return null;
    }
    JournalEntry journal = firstPelunasanKomponenJournal(payoff.getId());
    if (journal == null) {
      return null;
    }
    String noTransaksi =
        trimToNull(
            TransaksiNoBuktiHelper.resolveNoBukti(null, journal.getEventType(), journal.getCreatedAt()));
    if (noTransaksi == null) {
      return null;
    }

    Long userId =
        journal.getCreatedByUserId() != null
            ? journal.getCreatedByUserId()
            : payoff.getUserPengajuId();
    Long otorId = journal.getAuthorizedByUserId();
    if (otorId == null) {
      otorId = authorizedByResolver.resolveAuthorizedByUserId(payoff.getOtorisasiRequestId());
    }

    return new PrintValidasiHeader(
        noTransaksi,
        JENIS_LABEL_PELUNASAN,
        journal.getBusinessDate() != null ? journal.getBusinessDate() : payoff.getTanggalSistem(),
        journal.getCreatedAt() != null ? journal.getCreatedAt() : payoff.getCreatedAt(),
        payoff.getTotal(),
        baris2NorekNama(payoff.getLoanContractId(), payoff.getNomorRekeningKredit()),
        usernameOrDash(userId),
        otorId == null ? OTOR_KOSONG : usernameOrDash(otorId));
  }

  /**
   * Header dropping ACTIVE. Satu header untuk seluruh aktivasi. No. Transaksi = tampilan Laporan
   * Jurnal jurnal pencairan. Nominal = plafon. Baris 2 = norek + nama + no. kontrak.
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolveDroppingPosted(Long loanContractId) {
    if (loanContractId == null) {
      return null;
    }
    LoanContract loan = loanContractRepository.findById(loanContractId).orElse(null);
    if (loan == null) {
      return null;
    }
    if (!LoanContractStatus.ACTIVE.equals(loan.getStatus())) {
      return null;
    }
    JournalEntry journal = firstDroppingDisbursedJournal(loan.getId());
    if (journal == null) {
      return null;
    }
    String noTransaksi =
        trimToNull(
            TransaksiNoBuktiHelper.resolveNoBukti(null, journal.getEventType(), journal.getCreatedAt()));
    if (noTransaksi == null) {
      return null;
    }

    Long userId =
        journal.getCreatedByUserId() != null
            ? journal.getCreatedByUserId()
            : loan.getCreatedByUserId();
    Long otorId = journal.getAuthorizedByUserId();
    if (otorId == null) {
      otorId = authorizedByResolver.resolveAuthorizedByUserId(droppingOtorisasiRequestId(loan.getId()));
    }

    return new PrintValidasiHeader(
        noTransaksi,
        JENIS_LABEL_DROPPING,
        journal.getBusinessDate(),
        journal.getCreatedAt(),
        loan.getPlafon(),
        baris2Dropping(loan),
        usernameOrDash(userId),
        otorId == null ? OTOR_KOSONG : usernameOrDash(otorId));
  }

  /**
   * Header inventaris AKTIF (Pair 1). No. Transaksi = tampilan Laporan Jurnal jurnal Pair 1.
   * Nominal = nominal inventaris. Baris 2 = nomor inventaris + keterangan.
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolveInventarisPosted(Long inventarisId) {
    if (inventarisId == null) {
      return null;
    }
    TransaksiInventaris row = inventarisRepository.findById(inventarisId).orElse(null);
    if (row == null) {
      return null;
    }
    if (!TransaksiAmorStatuses.AKTIF.equals(row.getStatus())) {
      return null;
    }
    JournalEntry journal = firstJournal(JournalEventTypes.SRC_TRANSAKSI_INVENTARIS, row.getId());
    if (journal == null) {
      return null;
    }
    String noTransaksi =
        trimToNull(
            TransaksiNoBuktiHelper.resolveNoBukti(null, journal.getEventType(), journal.getCreatedAt()));
    if (noTransaksi == null) {
      return null;
    }

    Long userId =
        journal.getCreatedByUserId() != null
            ? journal.getCreatedByUserId()
            : row.getUserTransaksiId();
    Long otorId = journal.getAuthorizedByUserId();
    if (otorId == null) {
      otorId = authorizedByResolver.resolveAuthorizedByUserId(row.getOtorisasiRequestId());
    }

    return new PrintValidasiHeader(
        noTransaksi,
        JENIS_LABEL_INVENTARIS,
        journal.getBusinessDate() != null ? journal.getBusinessDate() : row.getTanggalSet(),
        journal.getCreatedAt() != null ? journal.getCreatedAt() : row.getCreatedAt(),
        row.getNominal(),
        baris2NomorKeterangan(row.getNomorInventaris(), row.getKeterangan()),
        usernameOrDash(userId),
        otorId == null ? OTOR_KOSONG : usernameOrDash(otorId));
  }

  /**
   * Header penyelesaian inventaris SELESAI. Peristiwa baru, meski jurnal Pair 2 catch-up + jurnal
   * khusus. No. Transaksi = tampilan Laporan Jurnal jurnal penyelesaian (INVENTARIS_SETTLE).
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolveInventarisPenyelesaianPosted(Long inventarisId) {
    if (inventarisId == null) {
      return null;
    }
    TransaksiInventaris row = inventarisRepository.findById(inventarisId).orElse(null);
    if (row == null) {
      return null;
    }
    if (!TransaksiAmorStatuses.SELESAI.equals(row.getStatus())) {
      return null;
    }
    JournalEntry journal = firstInventarisSettleJournal(row);
    if (journal == null) {
      return null;
    }
    String noTransaksi =
        trimToNull(
            TransaksiNoBuktiHelper.resolveNoBukti(null, journal.getEventType(), journal.getCreatedAt()));
    if (noTransaksi == null) {
      return null;
    }

    Long userId =
        journal.getCreatedByUserId() != null
            ? journal.getCreatedByUserId()
            : row.getUserPenyelesaianId();

    return new PrintValidasiHeader(
        noTransaksi,
        JENIS_LABEL_INVENTARIS_PENYELESAIAN,
        journal.getBusinessDate() != null ? journal.getBusinessDate() : row.getTanggalPenyelesaian(),
        journal.getCreatedAt() != null ? journal.getCreatedAt() : row.getUpdatedAt(),
        row.getNominal(),
        baris2NomorKeterangan(row.getNomorInventaris(), row.getKeteranganPenyelesaian()),
        usernameOrDash(userId),
        OTOR_KOSONG);
  }

  /**
   * Header BDD AKTIF (Pair 1). No. Transaksi = tampilan Laporan Jurnal jurnal Pair 1. Baris 2 =
   * keterangan.
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolveBddPosted(Long bddId) {
    if (bddId == null) {
      return null;
    }
    TransaksiBdd row = bddRepository.findById(bddId).orElse(null);
    if (row == null) {
      return null;
    }
    if (!TransaksiAmorStatuses.AKTIF.equals(row.getStatus())) {
      return null;
    }
    JournalEntry journal = firstJournal(JournalEventTypes.SRC_TRANSAKSI_BDD, row.getId());
    if (journal == null) {
      return null;
    }
    String noTransaksi =
        trimToNull(
            TransaksiNoBuktiHelper.resolveNoBukti(null, journal.getEventType(), journal.getCreatedAt()));
    if (noTransaksi == null) {
      return null;
    }

    Long userId =
        journal.getCreatedByUserId() != null
            ? journal.getCreatedByUserId()
            : row.getUserTransaksiId();
    Long otorId = journal.getAuthorizedByUserId();
    if (otorId == null) {
      otorId = authorizedByResolver.resolveAuthorizedByUserId(row.getOtorisasiRequestId());
    }

    return new PrintValidasiHeader(
        noTransaksi,
        JENIS_LABEL_BDD,
        journal.getBusinessDate() != null ? journal.getBusinessDate() : row.getTanggalSet(),
        journal.getCreatedAt() != null ? journal.getCreatedAt() : row.getCreatedAt(),
        row.getNominal(),
        trimToEmpty(row.getKeterangan()),
        usernameOrDash(userId),
        otorId == null ? OTOR_KOSONG : usernameOrDash(otorId));
  }

  /**
   * Header create persediaan AKTIF. No. Transaksi = tampilan Laporan Jurnal jurnal pengadaan.
   * Nominal = harga. Baris 2 = nopol/nama + keterangan. Tanpa otor.
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolvePersediaanCreatePosted(Long persediaanId) {
    TransaksiPersediaan row = requireAktifPersediaan(persediaanId);
    if (row == null) {
      return null;
    }
    JournalEntry journal = journalOfPersediaanCreate(row);
    if (journal == null) {
      return null;
    }
    return headerPersediaan(
        journal,
        JENIS_LABEL_PERSEDIAAN,
        row.getHarga(),
        row,
        row.getUserTransaksiId(),
        null);
  }

  /**
   * Header pengkinian harga yang memposting jurnal penyesuaian. Return {@code null} jika jejak
   * terbaru tidak punya jurnal (pengkinian tanpa Δ harga).
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolvePersediaanPengkinianPosted(Long persediaanId) {
    TransaksiPersediaan row = requireAktifPersediaan(persediaanId);
    if (row == null) {
      return null;
    }
    PersediaanPengkinianJejak jejak =
        persediaanPengkinianJejakRepository
            .findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(persediaanId)
            .orElse(null);
    if (jejak == null || jejak.getJournalEntryId() == null) {
      return null;
    }
    JournalEntry journal = journalEntryRepository.findById(jejak.getJournalEntryId()).orElse(null);
    if (journal == null) {
      return null;
    }
    return headerPersediaan(
        journal,
        JENIS_LABEL_PERSEDIAAN_PENGKINIAN,
        nominalDelta(jejak.getHargaLama(), jejak.getHargaBaru()),
        row,
        journal.getCreatedByUserId() != null ? journal.getCreatedByUserId() : jejak.getUserId(),
        journal.getAuthorizedByUserId());
  }

  /** True jika jejak pengkinian terbaru punya jurnal penyesuaian. */
  @Transactional(readOnly = true)
  public boolean pengkinianHasPostedJournal(Long persediaanId) {
    if (persediaanId == null) {
      return false;
    }
    return persediaanPengkinianJejakRepository
        .findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(persediaanId)
        .map(j -> j.getJournalEntryId() != null)
        .orElse(false);
  }

  /**
   * Header convert Kendaraan → Agunan. No. Transaksi = tampilan Laporan Jurnal jurnal convert.
   * Nominal = harga buku.
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolvePersediaanConvertPosted(Long persediaanId) {
    if (persediaanId == null) {
      return null;
    }
    TransaksiPersediaan row = persediaanRepository.findById(persediaanId).orElse(null);
    if (row == null) {
      return null;
    }
    if (!PersediaanStatus.DIPINDAHKAN_AGUNAN.equals(row.getStatus())) {
      return null;
    }
    PersediaanConvertJejak jejak =
        persediaanConvertJejakRepository
            .findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(persediaanId)
            .orElse(null);
    if (jejak == null) {
      return null;
    }
    JournalEntry journal = journalOfPersediaanEvent(jejak.getJournalEntryId(), JournalEventTypes.SRC_PERSEDIAAN_CONVERT, persediaanId);
    if (journal == null) {
      return null;
    }
    return headerPersediaan(
        journal,
        JENIS_LABEL_PERSEDIAAN_CONVERT,
        jejak.getHarga() != null ? jejak.getHarga() : row.getHarga(),
        row,
        journal.getCreatedByUserId() != null ? journal.getCreatedByUserId() : jejak.getUserId(),
        journal.getAuthorizedByUserId());
  }

  /**
   * Header mutasi tambah/jual. Satu peristiwa = jejak terbaru. Nominal = harga mutasi.
   */
  @Transactional(readOnly = true)
  public PrintValidasiHeader resolvePersediaanMutasiPosted(Long persediaanId) {
    TransaksiPersediaan row = requireAktifPersediaan(persediaanId);
    if (row == null) {
      return null;
    }
    PersediaanMutasiJejak jejak =
        persediaanMutasiJejakRepository
            .findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(persediaanId)
            .orElse(null);
    if (jejak == null) {
      return null;
    }
    JournalEntry journal =
        journalOfPersediaanEvent(
            jejak.getJournalEntryId(), JournalEventTypes.SRC_PERSEDIAAN_MUTASI, persediaanId);
    if (journal == null) {
      return null;
    }
    boolean jual = "JUAL".equalsIgnoreCase(jejak.getArah());
    return headerPersediaan(
        journal,
        jual ? JENIS_LABEL_PERSEDIAAN_JUAL : JENIS_LABEL_PERSEDIAAN_TAMBAH,
        jejak.getHargaTotal() != null ? jejak.getHargaTotal() : row.getHarga(),
        row,
        journal.getCreatedByUserId() != null ? journal.getCreatedByUserId() : jejak.getUserId(),
        journal.getAuthorizedByUserId());
  }

  private TransaksiPersediaan requireAktifPersediaan(Long persediaanId) {
    if (persediaanId == null) {
      return null;
    }
    TransaksiPersediaan row = persediaanRepository.findById(persediaanId).orElse(null);
    if (row == null) {
      return null;
    }
    if (!PersediaanStatus.AKTIF.equals(row.getStatus())) {
      return null;
    }
    return row;
  }

  private JournalEntry journalOfPersediaanCreate(TransaksiPersediaan row) {
    if (row.getJournalEntryId() != null) {
      JournalEntry byId = journalEntryRepository.findById(row.getJournalEntryId()).orElse(null);
      if (byId != null) {
        return byId;
      }
    }
    return firstJournal(JournalEventTypes.SRC_TRANSAKSI_PERSEDIAAN, row.getId());
  }

  private JournalEntry journalOfPersediaanEvent(
      Long journalEntryId, String sourceType, Long persediaanId) {
    if (journalEntryId != null) {
      JournalEntry byId = journalEntryRepository.findById(journalEntryId).orElse(null);
      if (byId != null) {
        return byId;
      }
    }
    List<JournalEntry> journals =
        journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(sourceType, persediaanId);
    if (journals == null || journals.isEmpty()) {
      return null;
    }
    return journals.get(journals.size() - 1);
  }

  private PrintValidasiHeader headerPersediaan(
      JournalEntry journal,
      String jenisLabel,
      BigDecimal nominal,
      TransaksiPersediaan row,
      Long userIdFallback,
      Long otorIdFromJournal) {
    String noTransaksi =
        trimToNull(
            TransaksiNoBuktiHelper.resolveNoBukti(
                null, journal.getEventType(), journal.getCreatedAt()));
    if (noTransaksi == null) {
      return null;
    }
    Long userId = journal.getCreatedByUserId() != null ? journal.getCreatedByUserId() : userIdFallback;
    Long otorId = otorIdFromJournal != null ? otorIdFromJournal : journal.getAuthorizedByUserId();
    return new PrintValidasiHeader(
        noTransaksi,
        jenisLabel,
        journal.getBusinessDate() != null ? journal.getBusinessDate() : row.getTanggalSet(),
        journal.getCreatedAt() != null ? journal.getCreatedAt() : row.getCreatedAt(),
        nominal,
        baris2Persediaan(row),
        usernameOrDash(userId),
        otorId == null ? OTOR_KOSONG : usernameOrDash(otorId));
  }

  private static String baris2Persediaan(TransaksiPersediaan row) {
    String identitas;
    if (PersediaanJenis.LAINNYA.name().equals(row.getJenis())) {
      identitas = trimToEmpty(row.getNama());
    } else {
      identitas = trimToEmpty(row.getNomorPolisi());
      if (identitas.isEmpty()) {
        identitas =
            String.join(
                    " ",
                    trimToEmpty(row.getJenisKendaraan()),
                    trimToEmpty(row.getMerk()),
                    trimToEmpty(row.getTipe()))
                .trim();
      }
    }
    if (identitas.isEmpty()) {
      identitas = "Persediaan #" + row.getId();
    }
    return baris2NomorKeterangan(identitas, row.getKeterangan());
  }

  private static BigDecimal nominalDelta(BigDecimal lama, BigDecimal baru) {
    if (lama == null && baru == null) {
      return BigDecimal.ZERO;
    }
    if (lama == null) {
      return baru.abs();
    }
    if (baru == null) {
      return lama.abs();
    }
    return baru.subtract(lama).abs();
  }

  private JournalEntry firstJournal(String sourceType, Long sourceId) {
    List<JournalEntry> journals =
        journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(sourceType, sourceId);
    if (journals == null || journals.isEmpty()) {
      return null;
    }
    return journals.get(0);
  }

  /**
   * Pilih jurnal komponen pelunasan (bukan PPKA/amortisasi) agar No. Transaksi Laporan Jurnal =
   * PELUNASAN…. Pokok diutamakan bila ada.
   */
  private JournalEntry firstPelunasanKomponenJournal(Long earlyPayoffId) {
    List<JournalEntry> journals =
        journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_EARLY_PAYOFF, earlyPayoffId);
    if (journals == null || journals.isEmpty()) {
      return null;
    }
    JournalEntry fallback = null;
    for (JournalEntry journal : journals) {
      if (journal == null) {
        continue;
      }
      if (JournalEventTypes.EARLY_PAYOFF_POKOK.equals(journal.getEventType())) {
        return journal;
      }
      if (fallback == null && isPelunasanKomponen(journal.getEventType())) {
        fallback = journal;
      }
    }
    return fallback;
  }

  private static boolean isPelunasanKomponen(String eventType) {
    return JournalEventTypes.EARLY_PAYOFF_POKOK.equals(eventType)
        || JournalEventTypes.EARLY_PAYOFF_BUNGA.equals(eventType)
        || JournalEventTypes.EARLY_PAYOFF_PENALTY.equals(eventType)
        || JournalEventTypes.EARLY_PAYOFF_DENDA.equals(eventType);
  }

  /**
   * Jurnal penyelesaian khusus (INVENTARIS_SETTLE), bukan Pair 2 catch-up. Satu peristiwa = satu
   * header.
   */
  private JournalEntry firstInventarisSettleJournal(TransaksiInventaris row) {
    if (row.getSettleSpecialJournalEntryId() != null) {
      JournalEntry byId =
          journalEntryRepository.findById(row.getSettleSpecialJournalEntryId()).orElse(null);
      if (byId != null) {
        return byId;
      }
    }
    return firstJournal(JournalEventTypes.SRC_INVENTARIS_SETTLE, row.getId());
  }

  private static String baris2NomorKeterangan(String nomor, String keterangan) {
    String n = trimToEmpty(nomor);
    String k = trimToEmpty(keterangan);
    if (n.isEmpty()) {
      return k;
    }
    if (k.isEmpty()) {
      return n;
    }
    return n + " " + k;
  }

  private JournalEntry firstDroppingDisbursedJournal(Long loanContractId) {
    List<ActivationStubJournal> stubs =
        activationStubJournalRepository.findByLoanContractIdOrderByIdAsc(loanContractId);
    if (stubs == null || stubs.isEmpty()) {
      return null;
    }
    List<Long> stubIds = new ArrayList<>();
    for (ActivationStubJournal stub : stubs) {
      if (stub != null && stub.getId() != null && !stub.isReversed()) {
        stubIds.add(stub.getId());
      }
    }
    if (stubIds.isEmpty()) {
      return null;
    }
    List<JournalEntry> journals =
        journalEntryRepository.findBySourceTypeAndSourceIdInOrderByIdAsc(
            JournalEventTypes.SRC_LOAN_ACTIVATION, stubIds);
    if (journals == null || journals.isEmpty()) {
      return null;
    }
    for (JournalEntry journal : journals) {
      if (journal != null && JournalEventTypes.LOAN_DISBURSED.equals(journal.getEventType())) {
        return journal;
      }
    }
    return null;
  }

  private Long droppingOtorisasiRequestId(Long loanContractId) {
    List<ActivationStubJournal> stubs =
        activationStubJournalRepository.findByLoanContractIdOrderByIdAsc(loanContractId);
    if (stubs == null) {
      return null;
    }
    for (ActivationStubJournal stub : stubs) {
      if (stub != null && stub.getOtorisasiRequestId() != null) {
        return stub.getOtorisasiRequestId();
      }
    }
    return null;
  }

  private String baris2Dropping(LoanContract loan) {
    String norekNama = baris2NorekNama(loan.getId(), loan.getNomorRekeningKredit());
    String kontrak = trimToEmpty(loan.getNomorKontrak());
    if (norekNama.isEmpty()) {
      return kontrak;
    }
    if (kontrak.isEmpty()) {
      return norekNama;
    }
    return norekNama + " " + kontrak;
  }

  private String baris2Setoran(TransaksiDeposit deposit) {
    return baris2NorekNama(deposit.getLoanContractId(), deposit.getNomorRekeningKredit());
  }

  private String baris2NorekNama(Long loanContractId, String nomorRekeningKredit) {
    String norek = trimToEmpty(nomorRekeningKredit);
    String nama = "";
    if (loanContractId != null) {
      LoanContract loan = loanContractRepository.findById(loanContractId).orElse(null);
      if (loan != null && loan.getDebtorId() != null) {
        Debitur d = debiturRepository.findById(loan.getDebtorId()).orElse(null);
        if (d != null) {
          nama = trimToEmpty(d.getNamaLengkap());
        }
      }
    }
    if (norek.isEmpty()) {
      return nama;
    }
    if (nama.isEmpty()) {
      return norek;
    }
    return norek + " " + nama;
  }

  /**
   * Titipan: norek + nama bila tersedia. Tunai/non-tunai tanpa norek: keterangan user.
   */
  private String baris2NorekNamaAtauKeterangan(
      Long loanContractId, String nomorRekeningKredit, String keterangan) {
    String norek = trimToEmpty(nomorRekeningKredit);
    if (!norek.isEmpty() || loanContractId != null) {
      String norekNama = baris2NorekNama(loanContractId, nomorRekeningKredit);
      if (!norekNama.isEmpty()) {
        return norekNama;
      }
    }
    return trimToEmpty(keterangan);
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

  private static String txnCodeOfBiaya(String channel) {
    if (TransaksiExpense.CHANNEL_TUNAI.equals(channel)) {
      return TransaksiTxnCodes.BIAYA_TUNAI;
    }
    if (TransaksiExpense.CHANNEL_NON_TUNAI.equals(channel)) {
      return TransaksiTxnCodes.BIAYA_NON_TUNAI;
    }
    return TransaksiTxnCodes.BIAYA_TITIPAN;
  }

  private String baris2Pemindahbukuan(TransaksiTransfer transfer) {
    String sumber = trimToEmpty(transfer.getNomorRekeningSumber());
    String tujuan = trimToEmpty(transfer.getNomorRekeningTujuan());
    if (sumber.isEmpty()) {
      return tujuan;
    }
    if (tujuan.isEmpty()) {
      return sumber;
    }
    return sumber + " " + tujuan;
  }

  /**
   * Prefer keterangan user jurnal; else keterangan baris user; else keterangan sistem jurnal.
   */
  private String baris2LedgerLokal(TransaksiLedgerLokal row, JournalEntry journal) {
    String journalUser = trimToNull(journal.getKeteranganUser());
    if (journalUser != null) {
      return journalUser;
    }
    LinkedHashSet<String> unik = new LinkedHashSet<>();
    List<TransaksiLedgerLokalLine> lines =
        ledgerLokalLineRepository.findByLedgerIdOrderByLineNoAsc(row.getId());
    if (lines != null) {
      for (TransaksiLedgerLokalLine line : lines) {
        String ket = line == null ? null : trimToNull(line.getKeterangan());
        if (ket != null) {
          unik.add(ket);
        }
      }
    }
    if (!unik.isEmpty()) {
      return String.join(" ", unik);
    }
    return trimToEmpty(journal.getKeterangan());
  }

  private String noTransaksiAsal(TransaksiReversal rev) {
    String stored = trimToNull(rev.getSourceKodeTransaksi());
    if (TransaksiTxnCodes.isReversibleSource(rev.getSourceTxnCode()) && stored != null) {
      return stored;
    }
    JournalEntry origin = firstOriginalJournal(rev);
    if (origin != null) {
      String kodeTeller = stored != null && stored.matches("\\d{16}") ? stored : null;
      String resolved =
          TransaksiNoBuktiHelper.resolveNoBukti(
              kodeTeller, origin.getEventType(), origin.getCreatedAt());
      if (trimToNull(resolved) != null) {
        return resolved;
      }
    }
    return stored == null ? "" : stored;
  }

  private JournalEntry firstOriginalJournal(TransaksiReversal rev) {
    String sourceTable = rev.getSourceTable();
    Long sourceId = rev.getSourceId();
    if (sourceTable == null || sourceId == null) {
      return null;
    }
    List<JournalEntry> journals = loadOriginalJournals(sourceTable, sourceId);
    if (journals == null || journals.isEmpty()) {
      return null;
    }
    if (TransaksiReversal.SRC_LOAN_ACTIVATION.equals(sourceTable)) {
      for (JournalEntry journal : journals) {
        if (journal != null && JournalEventTypes.LOAN_DISBURSED.equals(journal.getEventType())) {
          return journal;
        }
      }
    }
    return journals.get(0);
  }

  private List<JournalEntry> loadOriginalJournals(String sourceTable, Long sourceId) {
    if (TransaksiReversal.SRC_LOAN_ACTIVATION.equals(sourceTable)) {
      List<ActivationStubJournal> stubs =
          activationStubJournalRepository.findByLoanContractIdOrderByIdAsc(sourceId);
      if (stubs == null || stubs.isEmpty()) {
        return List.of();
      }
      List<Long> stubIds = new ArrayList<>();
      for (ActivationStubJournal stub : stubs) {
        if (stub != null && stub.getId() != null) {
          stubIds.add(stub.getId());
        }
      }
      if (stubIds.isEmpty()) {
        return List.of();
      }
      return journalEntryRepository.findBySourceTypeAndSourceIdInOrderByIdAsc(
          JournalEventTypes.SRC_LOAN_ACTIVATION, stubIds);
    }
    if (TransaksiReversal.SRC_PERSEDIAAN_ADJUST.equals(sourceTable)) {
      return journalById(
          persediaanPengkinianJejakRepository
              .findById(sourceId)
              .map(j -> j.getJournalEntryId())
              .orElse(null));
    }
    if (TransaksiReversal.SRC_PERSEDIAAN_MUTASI.equals(sourceTable)) {
      return journalById(
          persediaanMutasiJejakRepository
              .findById(sourceId)
              .map(j -> j.getJournalEntryId())
              .orElse(null));
    }
    if (TransaksiReversal.SRC_PERSEDIAAN_CONVERT.equals(sourceTable)) {
      return journalById(
          persediaanConvertJejakRepository
              .findById(sourceId)
              .map(j -> j.getJournalEntryId())
              .orElse(null));
    }
    if (TransaksiReversal.SRC_INVENTARIS_SETTLE.equals(sourceTable)) {
      List<JournalEntry> settle = new ArrayList<>();
      settle.addAll(
          journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
              JournalEventTypes.SRC_INVENTARIS_SETTLE_PAIR2, sourceId));
      settle.addAll(
          journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
              JournalEventTypes.SRC_INVENTARIS_SETTLE, sourceId));
      return settle;
    }
    return journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(sourceTable, sourceId);
  }

  private List<JournalEntry> journalById(Long journalEntryId) {
    if (journalEntryId == null) {
      return List.of();
    }
    return journalEntryRepository.findById(journalEntryId).map(List::of).orElse(List.of());
  }

  private String usernameOrDash(Long userId) {
    if (userId == null) {
      return OTOR_KOSONG;
    }
    UserAccount user = userAccountRepository.findById(userId).orElse(null);
    String username = user == null ? null : trimToNull(user.getUsername());
    return username == null ? OTOR_KOSONG : username;
  }

  private static String trimToNull(String s) {
    if (s == null) {
      return null;
    }
    String t = s.trim();
    return t.isEmpty() ? null : t;
  }

  private static String trimToEmpty(String s) {
    return s == null ? "" : s.trim();
  }
}
