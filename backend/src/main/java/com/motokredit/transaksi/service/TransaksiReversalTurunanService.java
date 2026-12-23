package com.motokredit.transaksi.service;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.domain.AutoDebetAllocation;
import com.motokredit.eod.repo.AutoDebetAllocationRepository;
import com.motokredit.loan.domain.ActivationStubJournal;
import com.motokredit.loan.repo.ActivationStubJournalRepository;
import com.motokredit.master.transaksi.domain.MasterTransaksiGlobal;
import com.motokredit.master.transaksi.repo.MasterTransaksiGlobalRepository;
import com.motokredit.pembukuan.persediaan.domain.PersediaanStatus;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import com.motokredit.pembukuan.persediaan.repo.PersediaanConvertJejakRepository;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanRepository;
import com.motokredit.pembukuan.rincianaba.domain.RincianAba;
import com.motokredit.pembukuan.rincianaba.service.RincianAbaService;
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
import com.motokredit.transaksi.repo.TransaksiTransferRepository;
import com.motokredit.transaksi.repo.TransaksiWithdrawalRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gate turunan Phase R3 + patch 3.1. Pemeriksa dipisah per {@code source_table}. Transaksi {@code
 * REVERSED} tidak memblokir. Reverse {@code MENUNGGU_OTOR} pada sumber lain tidak mengubah status
 * sumber itu, jadi sumber yang masih POSTED tetap dihitung hidup.
 *
 * <p>Cakupan teller: transaksi titipan POSTED yang lebih baru pada kontrak yang sama, plus mutasi
 * titipan non-teller yang masih hidup (pelunasan, auto/manual debet, convert titipan, dropping Pair
 * 1). Urutan memakai {@code created_at}; jika timestamp sama pada tabel yang sama, id lebih besar
 * dianggap lebih baru. Timestamp sama lintas tabel dianggap pemblokir.
 */
@Service
public class TransaksiReversalTurunanService {

  public static final String MSG_PREFIX =
      "Tidak dapat di-reversal karena masih ada transaksi lanjutan: ";
  public static final String MSG_SUFFIX = ". Reverse dulu transaksi lanjutan.";
  public static final String MSG_SUFFIX_TITIPAN_BERLAKU =
      ". Saldo titipan tidak dapat diubah selama transaksi itu masih berlaku.";
  public static final String MSG_URUTAN_TIDAK_PASTI =
      "Tidak dapat di-reversal: urutan transaksi sumber tidak dapat ditentukan.";

  private static final String TBL_EARLY_PAYOFF = "EARLY_PAYOFF";
  private static final String TBL_AUTO_DEBET_ALLOC = "AUTO_DEBET_ALLOC";
  private static final String TBL_PERSEDIAAN_CONVERT = "PERSEDIAAN_CONVERT";
  private static final String TBL_DROPPING_PAIR1 = "DROPPING_PAIR1";

  private static final List<String> STATUS_PELUNASAN_HIDUP =
      List.of(TransaksiEarlyPayoff.STATUS_POSTED, TransaksiEarlyPayoff.STATUS_MENUNGGU_OTOR);

  private final TransaksiDepositRepository depositRepository;
  private final TransaksiWithdrawalRepository withdrawalRepository;
  private final TransaksiTransferRepository transferRepository;
  private final TransaksiIncomeRepository incomeRepository;
  private final TransaksiExpenseRepository expenseRepository;
  private final TransaksiKasKasanahRepository kasKasanahRepository;
  private final TransaksiKasKasanahService kasKasanahService;
  private final TransaksiLedgerLokalRepository ledgerLokalRepository;
  private final TransaksiLedgerLokalLineRepository ledgerLokalLineRepository;
  private final TransaksiPersediaanRepository persediaanRepository;
  private final RincianAbaService rincianAbaService;
  private final UserAccountRepository userAccountRepository;
  private final CabangTrxJurnalService cabangTrxJurnalService;
  private final TransaksiEarlyPayoffRepository earlyPayoffRepository;
  private final AutoDebetAllocationRepository autoDebetAllocationRepository;
  private final JournalEntryRepository journalEntryRepository;
  private final JournalLineRepository journalLineRepository;
  private final ActivationStubJournalRepository activationStubJournalRepository;
  private final MasterTransaksiGlobalRepository masterTransaksiGlobalRepository;
  private final PersediaanConvertJejakRepository convertJejakRepository;

  public TransaksiReversalTurunanService(
      TransaksiDepositRepository depositRepository,
      TransaksiWithdrawalRepository withdrawalRepository,
      TransaksiTransferRepository transferRepository,
      TransaksiIncomeRepository incomeRepository,
      TransaksiExpenseRepository expenseRepository,
      TransaksiKasKasanahRepository kasKasanahRepository,
      TransaksiKasKasanahService kasKasanahService,
      TransaksiLedgerLokalRepository ledgerLokalRepository,
      TransaksiLedgerLokalLineRepository ledgerLokalLineRepository,
      TransaksiPersediaanRepository persediaanRepository,
      RincianAbaService rincianAbaService,
      UserAccountRepository userAccountRepository,
      CabangTrxJurnalService cabangTrxJurnalService,
      TransaksiEarlyPayoffRepository earlyPayoffRepository,
      AutoDebetAllocationRepository autoDebetAllocationRepository,
      JournalEntryRepository journalEntryRepository,
      JournalLineRepository journalLineRepository,
      ActivationStubJournalRepository activationStubJournalRepository,
      MasterTransaksiGlobalRepository masterTransaksiGlobalRepository,
      PersediaanConvertJejakRepository convertJejakRepository) {
    this.depositRepository = depositRepository;
    this.withdrawalRepository = withdrawalRepository;
    this.transferRepository = transferRepository;
    this.incomeRepository = incomeRepository;
    this.expenseRepository = expenseRepository;
    this.kasKasanahRepository = kasKasanahRepository;
    this.kasKasanahService = kasKasanahService;
    this.ledgerLokalRepository = ledgerLokalRepository;
    this.ledgerLokalLineRepository = ledgerLokalLineRepository;
    this.persediaanRepository = persediaanRepository;
    this.rincianAbaService = rincianAbaService;
    this.userAccountRepository = userAccountRepository;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
    this.earlyPayoffRepository = earlyPayoffRepository;
    this.autoDebetAllocationRepository = autoDebetAllocationRepository;
    this.journalEntryRepository = journalEntryRepository;
    this.journalLineRepository = journalLineRepository;
    this.activationStubJournalRepository = activationStubJournalRepository;
    this.masterTransaksiGlobalRepository = masterTransaksiGlobalRepository;
    this.convertJejakRepository = convertJejakRepository;
  }

  /**
   * Transaksi titipan hidup pada kontrak yang lebih baru dari {@code waktu}. Dipakai reverse
   * convert jalur titipan.
   */
  @Transactional(readOnly = true)
  public String alasanTitipanSetelah(Long loanContractId, Instant waktu) {
    if (loanContractId == null || waktu == null) {
      return MSG_URUTAN_TIDAK_PASTI;
    }
    Map<String, TurunanItem> found = new LinkedHashMap<>();
    collectTitipanPadaKontrak(
        found, TransaksiReversal.SRC_PERSEDIAAN_CONVERT, -1L, waktu, loanContractId);
    return pesanJikaAda(found);
  }

  /** Daftar tampilan turunan pemblokir; kosong jika tidak ada. Tidak mengubah gate reverse. */
  @Transactional(readOnly = true)
  public List<String> daftarTurunan(String sourceTable, Long sourceId) {
    return pecahDaftar(alasanTurunan(sourceTable, sourceId));
  }

  static List<String> pecahDaftar(String reason) {
    if (reason == null || reason.isBlank()) {
      return List.of();
    }
    if (!reason.startsWith(MSG_PREFIX)) {
      return List.of(reason);
    }
    String rest = reason.substring(MSG_PREFIX.length());
    if (rest.endsWith(MSG_SUFFIX)) {
      rest = rest.substring(0, rest.length() - MSG_SUFFIX.length());
    } else if (rest.endsWith(MSG_SUFFIX_TITIPAN_BERLAKU)) {
      rest = rest.substring(0, rest.length() - MSG_SUFFIX_TITIPAN_BERLAKU.length());
    }
    if (rest.isBlank()) {
      return List.of();
    }
    return List.of(rest.split(", "));
  }

  /** Null jika tidak ada turunan hidup yang memblokir. */
  @Transactional(readOnly = true)
  public String alasanTurunan(String sourceTable, Long sourceId) {
    if (sourceTable == null || sourceId == null) {
      return MSG_URUTAN_TIDAK_PASTI;
    }
    return switch (sourceTable) {
      case TransaksiReversal.SRC_DEPOSIT -> alasanTurunanDeposit(sourceId);
      case TransaksiReversal.SRC_WITHDRAWAL -> alasanTurunanWithdrawal(sourceId);
      case TransaksiReversal.SRC_TRANSFER -> alasanTurunanTransfer(sourceId);
      case TransaksiReversal.SRC_INCOME -> alasanTurunanIncome(sourceId);
      case TransaksiReversal.SRC_EXPENSE -> alasanTurunanExpense(sourceId);
      case TransaksiReversal.SRC_KAS_KASANAH -> alasanTurunanKasKasanah(sourceId);
      case TransaksiReversal.SRC_LEDGER_LOKAL -> alasanTurunanLedger(sourceId);
      case TransaksiReversal.SRC_EARLY_PAYOFF -> alasanTurunanPelunasan(sourceId);
      case TransaksiReversal.SRC_LOAN_ACTIVATION -> alasanTurunanDropping(sourceId);
      default -> null;
    };
  }

  private String alasanTurunanDeposit(Long sourceId) {
    TransaksiDeposit row = depositRepository.findById(sourceId).orElse(null);
    if (row == null) {
      return null;
    }
    return alasanTitipanLebihBaru(
        TransaksiReversal.SRC_DEPOSIT,
        row.getId(),
        row.getCreatedAt(),
        row.getLoanContractId(),
        null);
  }

  private String alasanTurunanWithdrawal(Long sourceId) {
    TransaksiWithdrawal row = withdrawalRepository.findById(sourceId).orElse(null);
    if (row == null) {
      return null;
    }
    return alasanTitipanLebihBaru(
        TransaksiReversal.SRC_WITHDRAWAL,
        row.getId(),
        row.getCreatedAt(),
        row.getLoanContractId(),
        null);
  }

  private String alasanTurunanTransfer(Long sourceId) {
    TransaksiTransfer row = transferRepository.findById(sourceId).orElse(null);
    if (row == null) {
      return null;
    }
    return alasanTitipanLebihBaru(
        TransaksiReversal.SRC_TRANSFER,
        row.getId(),
        row.getCreatedAt(),
        row.getLoanContractIdSumber(),
        row.getLoanContractIdTujuan());
  }

  private String alasanTurunanIncome(Long sourceId) {
    TransaksiIncome row = incomeRepository.findById(sourceId).orElse(null);
    if (row == null
        || !TransaksiIncome.CHANNEL_TITIPAN.equals(row.getChannel())
        || row.getLoanContractId() == null) {
      return null;
    }
    return alasanTitipanLebihBaru(
        TransaksiReversal.SRC_INCOME,
        row.getId(),
        row.getCreatedAt(),
        row.getLoanContractId(),
        null);
  }

  private String alasanTurunanExpense(Long sourceId) {
    TransaksiExpense row = expenseRepository.findById(sourceId).orElse(null);
    if (row == null
        || !TransaksiExpense.CHANNEL_TITIPAN.equals(row.getChannel())
        || row.getLoanContractId() == null) {
      return null;
    }
    return alasanTitipanLebihBaru(
        TransaksiReversal.SRC_EXPENSE,
        row.getId(),
        row.getCreatedAt(),
        row.getLoanContractId(),
        null);
  }

  private String alasanTitipanLebihBaru(
      String sourceTable,
      Long sourceId,
      Instant createdAt,
      Long loanContractId,
      Long loanContractIdTujuan) {
    if (createdAt == null) {
      return MSG_URUTAN_TIDAK_PASTI;
    }
    Map<String, TurunanItem> found = new LinkedHashMap<>();
    collectTitipanPadaKontrak(found, sourceTable, sourceId, createdAt, loanContractId);
    if (loanContractIdTujuan != null && !loanContractIdTujuan.equals(loanContractId)) {
      collectTitipanPadaKontrak(found, sourceTable, sourceId, createdAt, loanContractIdTujuan);
    }
    return pesanJikaAda(found);
  }

  private void collectTitipanPadaKontrak(
      Map<String, TurunanItem> found,
      String sourceTable,
      Long sourceId,
      Instant createdAt,
      Long loanContractId) {
    if (loanContractId == null) {
      return;
    }
    collectTellerTitipanPadaKontrak(found, sourceTable, sourceId, createdAt, loanContractId);
    collectMutasiTitipanNonTellerPadaKontrak(found, sourceTable, sourceId, createdAt, loanContractId);
  }

  private void collectTellerTitipanPadaKontrak(
      Map<String, TurunanItem> found,
      String sourceTable,
      Long sourceId,
      Instant createdAt,
      Long loanContractId) {
    for (TransaksiDeposit row : safe(depositRepository.findByLoanContractIdOrderByCreatedAtDesc(loanContractId))) {
      if (hidupLebihBaru(
          TransaksiReversal.SRC_DEPOSIT,
          row.getId(),
          row.getCreatedAt(),
          TransaksiDeposit.STATUS_POSTED.equals(row.getStatus()),
          sourceTable,
          sourceId,
          createdAt)) {
        add(found, item(row.getCreatedAt(), TransaksiTxnCodes.labelOf(row.getTxnCode()), row.getKodeTransaksi(), row.getId()));
      }
    }
    for (TransaksiWithdrawal row :
        safe(withdrawalRepository.findByLoanContractIdOrderByCreatedAtDesc(loanContractId))) {
      if (hidupLebihBaru(
          TransaksiReversal.SRC_WITHDRAWAL,
          row.getId(),
          row.getCreatedAt(),
          TransaksiWithdrawal.STATUS_POSTED.equals(row.getStatus()),
          sourceTable,
          sourceId,
          createdAt)) {
        add(found, item(row.getCreatedAt(), TransaksiTxnCodes.labelOf(row.getTxnCode()), row.getKodeTransaksi(), row.getId()));
      }
    }
    for (TransaksiTransfer row : safe(transferRepository.findByLoanInvolvedOrderByCreatedAtDesc(loanContractId))) {
      if (hidupLebihBaru(
          TransaksiReversal.SRC_TRANSFER,
          row.getId(),
          row.getCreatedAt(),
          TransaksiTransfer.STATUS_POSTED.equals(row.getStatus()),
          sourceTable,
          sourceId,
          createdAt)) {
        add(found, item(row.getCreatedAt(), TransaksiTxnCodes.labelOf(row.getTxnCode()), row.getKodeTransaksi(), row.getId()));
      }
    }
    for (TransaksiIncome row : safe(incomeRepository.findByLoanContractIdOrderByCreatedAtDesc(loanContractId))) {
      if (!TransaksiIncome.CHANNEL_TITIPAN.equals(row.getChannel())) {
        continue;
      }
      if (hidupLebihBaru(
          TransaksiReversal.SRC_INCOME,
          row.getId(),
          row.getCreatedAt(),
          TransaksiIncome.STATUS_POSTED.equals(row.getStatus()),
          sourceTable,
          sourceId,
          createdAt)) {
        add(found, item(row.getCreatedAt(), TransaksiTxnCodes.labelOf(row.getTxnCode()), row.getKodeTransaksi(), row.getId()));
      }
    }
    for (TransaksiExpense row : safe(expenseRepository.findByLoanContractIdOrderByCreatedAtDesc(loanContractId))) {
      if (!TransaksiExpense.CHANNEL_TITIPAN.equals(row.getChannel())) {
        continue;
      }
      if (hidupLebihBaru(
          TransaksiReversal.SRC_EXPENSE,
          row.getId(),
          row.getCreatedAt(),
          TransaksiExpense.STATUS_POSTED.equals(row.getStatus()),
          sourceTable,
          sourceId,
          createdAt)) {
        add(found, item(row.getCreatedAt(), TransaksiTxnCodes.labelOf(row.getTxnCode()), row.getKodeTransaksi(), row.getId()));
      }
    }
  }

  private void collectMutasiTitipanNonTellerPadaKontrak(
      Map<String, TurunanItem> found,
      String sourceTable,
      Long sourceId,
      Instant createdAt,
      Long loanContractId) {
    boolean pelunasanPostedMemblokir =
        collectPelunasanPadaKontrak(found, sourceTable, sourceId, createdAt, loanContractId);
    collectAlokasiDebetPadaKontrak(
        found, sourceTable, sourceId, createdAt, loanContractId, pelunasanPostedMemblokir);
    collectConvertTitipanPadaKontrak(found, sourceTable, sourceId, createdAt, loanContractId);
    collectDroppingPair1TitipanPadaKontrak(found, sourceTable, sourceId, createdAt, loanContractId);
  }

  /**
   * @return true jika pelunasan POSTED pada kontrak ini sudah masuk daftar pemblokir
   */
  private boolean collectPelunasanPadaKontrak(
      Map<String, TurunanItem> found,
      String sourceTable,
      Long sourceId,
      Instant createdAt,
      Long loanContractId) {
    boolean postedMemblokir = false;
    for (TransaksiEarlyPayoff row :
        safe(earlyPayoffRepository.findByLoanContractIdAndStatusIn(loanContractId, STATUS_PELUNASAN_HIDUP))) {
      Instant waktu = waktuPelunasanUntukUrutan(row);
      if (!hidupLebihBaru(
          TBL_EARLY_PAYOFF, row.getId(), waktu, true, sourceTable, sourceId, createdAt)) {
        continue;
      }
      add(found, itemNonReversible(waktu, labelPelunasan(row), row.getId()));
      if (TransaksiEarlyPayoff.STATUS_POSTED.equals(row.getStatus())) {
        postedMemblokir = true;
      }
    }
    return postedMemblokir;
  }

  /**
   * POSTED: bandingkan {@code updated_at} karena {@code created_at} adalah waktu aju. MENUNGGU_OTOR:
   * {@code created_at} aju; Setuju nanti memakai saldo titipan berjalan.
   */
  private static Instant waktuPelunasanUntukUrutan(TransaksiEarlyPayoff row) {
    if (TransaksiEarlyPayoff.STATUS_POSTED.equals(row.getStatus())) {
      return row.getUpdatedAt();
    }
    return row.getCreatedAt();
  }

  private static String labelPelunasan(TransaksiEarlyPayoff row) {
    String norek = row.getNomorRekeningKredit();
    if (norek != null && !norek.isBlank()) {
      return "Pelunasan dipercepat (" + norek + ")";
    }
    return "Pelunasan dipercepat (#" + row.getId() + ")";
  }

  private void collectAlokasiDebetPadaKontrak(
      Map<String, TurunanItem> found,
      String sourceTable,
      Long sourceId,
      Instant createdAt,
      Long loanContractId,
      boolean pelunasanPostedMemblokir) {
    for (AutoDebetAllocation row :
        safe(autoDebetAllocationRepository.findByLoanContractIdOrderByBusinessDateAscIdAsc(loanContractId))) {
      if (!alokasiMengubahTitipan(row)) {
        continue;
      }
      String sumber = row.getSumber();
      if (AutoDebetAllocation.SUMBER_PELUNASAN_DIPERCEPAT.equals(sumber)) {
        if (TransaksiReversal.SRC_EARLY_PAYOFF.equals(sourceTable)) {
          continue;
        }
        if (pelunasanPostedMemblokir) {
          continue;
        }
        if (hidupLebihBaru(
            TBL_AUTO_DEBET_ALLOC,
            row.getId(),
            row.getCreatedAt(),
            true,
            sourceTable,
            sourceId,
            createdAt)) {
          add(found, itemLabelSaja(row.getCreatedAt(), "Pelunasan dipercepat"));
        }
        continue;
      }
      if (AutoDebetAllocation.SUMBER_AUTO_DEBET.equals(sumber)
          || sumber == null
          || sumber.isBlank()) {
        if (hidupLebihBaru(
            TBL_AUTO_DEBET_ALLOC,
            row.getId(),
            row.getCreatedAt(),
            true,
            sourceTable,
            sourceId,
            createdAt)) {
          add(found, itemLabelSaja(row.getCreatedAt(), "Auto debet"));
        }
        continue;
      }
      if (AutoDebetAllocation.SUMBER_MANUAL_DEBET.equals(sumber)
          && hidupLebihBaru(
              TBL_AUTO_DEBET_ALLOC,
              row.getId(),
              row.getCreatedAt(),
              true,
              sourceTable,
              sourceId,
              createdAt)) {
        add(found, itemLabelSaja(row.getCreatedAt(), "Manual debet"));
      }
    }
  }

  private static boolean alokasiMengubahTitipan(AutoDebetAllocation row) {
    if (row == null) {
      return false;
    }
    BigDecimal total = row.getTotalPotong() == null ? BigDecimal.ZERO : row.getTotalPotong();
    if (total.compareTo(BigDecimal.ZERO) > 0) {
      return true;
    }
    BigDecimal sebelum = row.getSaldoTitipanSebelum();
    BigDecimal sesudah = row.getSaldoTitipanSesudah();
    if (sebelum == null || sesudah == null) {
      return true;
    }
    return sebelum.compareTo(sesudah) != 0;
  }

  private void collectConvertTitipanPadaKontrak(
      Map<String, TurunanItem> found,
      String sourceTable,
      Long sourceId,
      Instant createdAt,
      Long loanContractId) {
    Long titipanCoaId = resolveTitipanNasabahCoaId();
    for (JournalEntry journal : safe(journalEntryRepository.findByLoanContractIdOrderByIdAsc(loanContractId))) {
      if (!isConvertJournal(journal)) {
        continue;
      }
      if (!convertMemotongTitipan(journal, titipanCoaId)) {
        continue;
      }
      if (convertJejakRepository.existsByJournalEntryIdAndReversedTrue(journal.getId())) {
        continue;
      }
      Long persediaanId = journal.getSourceId() != null ? journal.getSourceId() : journal.getId();
      if (hidupLebihBaru(
          TBL_PERSEDIAAN_CONVERT,
          journal.getId(),
          journal.getCreatedAt(),
          true,
          sourceTable,
          sourceId,
          createdAt)) {
        add(
            found,
            item(
                journal.getCreatedAt(),
                "Convert persediaan ke agunan",
                "#" + persediaanId,
                persediaanId));
      }
    }
  }

  private static boolean isConvertJournal(JournalEntry journal) {
    if (journal == null) {
      return false;
    }
    return JournalEventTypes.PERSEDIAAN_CONVERT.equals(journal.getEventType())
        || JournalEventTypes.SRC_PERSEDIAAN_CONVERT.equals(journal.getSourceType());
  }

  /**
   * Jalur titipan = baris jurnal menyentuh COA Titipan Nasabah. Jika COA atau baris tidak bisa
   * dipastikan, fail-closed: anggap pemblokir.
   */
  private boolean convertMemotongTitipan(JournalEntry journal, Long titipanCoaId) {
    if (titipanCoaId == null || journal.getId() == null) {
      return true;
    }
    List<JournalLine> lines = journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(journal.getId());
    if (lines == null || lines.isEmpty()) {
      return true;
    }
    for (JournalLine line : lines) {
      if (line != null && titipanCoaId.equals(line.getCoaId())) {
        return true;
      }
    }
    return false;
  }

  private void collectDroppingPair1TitipanPadaKontrak(
      Map<String, TurunanItem> found,
      String sourceTable,
      Long sourceId,
      Instant createdAt,
      Long loanContractId) {
    Long titipanCoaId = resolveTitipanNasabahCoaId();
    List<JournalEntry> journals =
        safe(journalEntryRepository.findByLoanContractIdOrderByIdAsc(loanContractId));
    boolean adaJurnalPair1 = false;
    for (JournalEntry journal : journals) {
      if (!isPair1Journal(journal)) {
        continue;
      }
      adaJurnalPair1 = true;
      if (!pair1MemotongTitipan(journal, titipanCoaId)) {
        continue;
      }
      if (hidupLebihBaru(
          TBL_DROPPING_PAIR1,
          journal.getId(),
          journal.getCreatedAt(),
          true,
          sourceTable,
          sourceId,
          createdAt)) {
        add(found, itemLabelSaja(journal.getCreatedAt(), "Dropping Pair 1"));
      }
    }
    if (adaJurnalPair1) {
      return;
    }
    for (ActivationStubJournal stub :
        safe(activationStubJournalRepository.findByLoanContractIdOrderByIdAsc(loanContractId))) {
      if (stub == null || !ActivationStubJournal.JENIS_PAIR1_BIAYA.equals(stub.getJenis())) {
        continue;
      }
      if (!stubPair1MemotongTitipan(stub, titipanCoaId)) {
        continue;
      }
      if (hidupLebihBaru(
          TBL_DROPPING_PAIR1,
          stub.getId(),
          stub.getCreatedAt(),
          true,
          sourceTable,
          sourceId,
          createdAt)) {
        add(found, itemLabelSaja(stub.getCreatedAt(), "Dropping Pair 1"));
      }
    }
  }

  private static boolean isPair1Journal(JournalEntry journal) {
    return journal != null && JournalEventTypes.LOAN_FEE_PAIR1.equals(journal.getEventType());
  }

  private boolean pair1MemotongTitipan(JournalEntry journal, Long titipanCoaId) {
    if (titipanCoaId == null || journal.getId() == null) {
      return true;
    }
    List<JournalLine> lines = journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(journal.getId());
    if (lines == null || lines.isEmpty()) {
      return true;
    }
    for (JournalLine line : lines) {
      if (line != null
          && titipanCoaId.equals(line.getCoaId())
          && JournalLine.SIDE_DEBET.equals(line.getSide())) {
        return true;
      }
    }
    return false;
  }

  private static boolean stubPair1MemotongTitipan(ActivationStubJournal stub, Long titipanCoaId) {
    if (titipanCoaId == null || stub.getCoaDebetId() == null) {
      return true;
    }
    return titipanCoaId.equals(stub.getCoaDebetId());
  }

  private Long resolveTitipanNasabahCoaId() {
    return masterTransaksiGlobalRepository
        .findById(MasterTransaksiGlobal.SINGLETON_ID)
        .map(MasterTransaksiGlobal::getTitipanNasabahCoaId)
        .orElse(null);
  }

  private String alasanTurunanDropping(Long loanContractId) {
    Instant waktu = waktuAktivasiDropping(loanContractId);
    if (waktu == null) {
      return MSG_URUTAN_TIDAK_PASTI;
    }
    Map<String, TurunanItem> found = new LinkedHashMap<>();
    collectTellerTitipanPadaKontrak(
        found, TransaksiReversal.SRC_LOAN_ACTIVATION, loanContractId, waktu, loanContractId);
    boolean pelunasanPostedMemblokir =
        collectPelunasanPadaKontrak(
            found, TransaksiReversal.SRC_LOAN_ACTIVATION, loanContractId, waktu, loanContractId);
    collectAlokasiDebetPadaKontrak(
        found,
        TransaksiReversal.SRC_LOAN_ACTIVATION,
        loanContractId,
        waktu,
        loanContractId,
        pelunasanPostedMemblokir);
    collectConvertSemuaPadaKontrak(
        found, TransaksiReversal.SRC_LOAN_ACTIVATION, loanContractId, waktu, loanContractId);
    return pesanJikaAda(found);
  }

  private Instant waktuAktivasiDropping(Long loanContractId) {
    Instant waktu = null;
    for (JournalEntry journal :
        safe(journalEntryRepository.findByLoanContractIdOrderByIdAsc(loanContractId))) {
      if (journal == null
          || !JournalEventTypes.SRC_LOAN_ACTIVATION.equals(journal.getSourceType())
          || journal.getCreatedAt() == null) {
        continue;
      }
      if (waktu == null || journal.getCreatedAt().isBefore(waktu)) {
        waktu = journal.getCreatedAt();
      }
    }
    if (waktu != null) {
      return waktu;
    }
    for (ActivationStubJournal stub :
        safe(activationStubJournalRepository.findByLoanContractIdOrderByIdAsc(loanContractId))) {
      if (stub == null || stub.getCreatedAt() == null) {
        continue;
      }
      if (waktu == null || stub.getCreatedAt().isBefore(waktu)) {
        waktu = stub.getCreatedAt();
      }
    }
    return waktu;
  }

  private void collectConvertSemuaPadaKontrak(
      Map<String, TurunanItem> found,
      String sourceTable,
      Long sourceId,
      Instant createdAt,
      Long loanContractId) {
    for (JournalEntry journal :
        safe(journalEntryRepository.findByLoanContractIdOrderByIdAsc(loanContractId))) {
      if (!isConvertJournal(journal)) {
        continue;
      }
      if (convertJejakRepository.existsByJournalEntryIdAndReversedTrue(journal.getId())) {
        continue;
      }
      Long persediaanId = journal.getSourceId() != null ? journal.getSourceId() : journal.getId();
      if (hidupLebihBaru(
          TBL_PERSEDIAAN_CONVERT,
          journal.getId(),
          journal.getCreatedAt(),
          true,
          sourceTable,
          sourceId,
          createdAt)) {
        add(
            found,
            item(
                journal.getCreatedAt(),
                "Convert persediaan ke agunan",
                "#" + persediaanId,
                persediaanId));
      }
    }
  }

  private String alasanTurunanPelunasan(Long sourceId) {
    TransaksiEarlyPayoff row = earlyPayoffRepository.findById(sourceId).orElse(null);
    if (row == null) {
      return null;
    }
    Instant waktu = waktuPelunasanUntukUrutan(row);
    if (waktu == null) {
      return MSG_URUTAN_TIDAK_PASTI;
    }
    Map<String, TurunanItem> found = new LinkedHashMap<>();
    collectTitipanPadaKontrak(
        found,
        TransaksiReversal.SRC_EARLY_PAYOFF,
        row.getId(),
        waktu,
        row.getLoanContractId());
    return pesanJikaAda(found);
  }

  private String alasanTurunanKasKasanah(Long sourceId) {
    TransaksiKasKasanah row = kasKasanahRepository.findById(sourceId).orElse(null);
    if (row == null) {
      return null;
    }
    if (row.getCreatedAt() == null) {
      return MSG_URUTAN_TIDAK_PASTI;
    }
    String dryRun = kasKasanahService.alasanReversalDenominasiTidakAman(row);
    if (dryRun == null) {
      return null;
    }
    Map<String, TurunanItem> found = new LinkedHashMap<>();
    String home = homeCabangKas(row);
    for (TransaksiKasKasanah other : safe(kasKasanahRepository.findByStatusOrderByCreatedAtAsc(
        TransaksiKasKasanah.STATUS_POSTED))) {
      if (other.getId() == null || other.getId().equals(row.getId())) {
        continue;
      }
      if (!hidupLebihBaru(
          TransaksiReversal.SRC_KAS_KASANAH,
          other.getId(),
          other.getCreatedAt(),
          true,
          TransaksiReversal.SRC_KAS_KASANAH,
          row.getId(),
          row.getCreatedAt())) {
        continue;
      }
      if (home != null && !home.equals(homeCabangKas(other))) {
        continue;
      }
      add(
          found,
          item(
              other.getCreatedAt(),
              TransaksiTxnCodes.labelOf(other.getTxnCode()),
              other.getKodeTransaksi(),
              other.getId()));
    }
    if (!found.isEmpty()) {
      return pesanJikaAda(found);
    }
    return dryRun;
  }

  private String alasanTurunanLedger(Long sourceId) {
    TransaksiLedgerLokal ledger = ledgerLokalRepository.findById(sourceId).orElse(null);
    if (ledger == null) {
      return null;
    }
    if (ledger.getCreatedAt() == null) {
      return MSG_URUTAN_TIDAK_PASTI;
    }
    List<TransaksiLedgerLokalLine> lines =
        ledgerLokalLineRepository.findByLedgerIdOrderByLineNoAsc(ledger.getId());
    Map<String, TurunanItem> found = new LinkedHashMap<>();
    for (TransaksiLedgerLokalLine line : safe(lines)) {
      if (line.getPersediaanId() != null) {
        collectTurunanJual(found, ledger, line.getPersediaanId());
      }
      if (line.isPembukaanRekening() && line.getCoaId() != null) {
        collectLedgerLebihBaruPadaCoa(found, ledger, line.getCoaId());
      }
      if (line.isPenempatanDeposito() && line.getRincianAbaId() != null) {
        collectTurunanPenempatan(found, ledger, line);
      }
    }
    return pesanJikaAda(found);
  }

  private void collectTurunanJual(
      Map<String, TurunanItem> found, TransaksiLedgerLokal ledger, Long persediaanId) {
    TransaksiPersediaan unit = persediaanRepository.findById(persediaanId).orElse(null);
    if (unit == null) {
      return;
    }
    if (PersediaanStatus.TERJUAL.equals(unit.getStatus())) {
      return;
    }
    String label =
        PersediaanStatus.DIPINDAHKAN_AGUNAN.equals(unit.getStatus())
            ? "Convert persediaan ke agunan"
            : "Perubahan unit setelah penjualan";
    add(found, item(unit.getUpdatedAt(), label, "#" + persediaanId, persediaanId));
  }

  private void collectTurunanPenempatan(
      Map<String, TurunanItem> found, TransaksiLedgerLokal ledger, TransaksiLedgerLokalLine line) {
    RincianAba deposito;
    try {
      deposito = rincianAbaService.requireById(line.getRincianAbaId());
    } catch (ApiException ex) {
      return;
    }
    if (deposito.isAktif()) {
      return;
    }
    if (line.getCoaId() != null) {
      collectLedgerLebihBaruPadaCoa(found, ledger, line.getCoaId());
    }
    if (found.isEmpty()) {
      add(found, item(depositoUpdated(deposito), "Pencairan Deposito", deposito.getNomorRekening(), deposito.getId()));
    }
  }

  private void collectLedgerLebihBaruPadaCoa(
      Map<String, TurunanItem> found, TransaksiLedgerLokal ledger, Long coaId) {
    List<TransaksiLedgerLokalLine> later =
        ledgerLokalLineRepository.findPostedLaterLinesOnCoa(
            coaId, ledger.getId(), ledger.getCreatedAt());
    for (TransaksiLedgerLokalLine line : safe(later)) {
      TransaksiLedgerLokal other = ledgerLokalRepository.findById(line.getLedgerId()).orElse(null);
      if (other == null || !TransaksiLedgerLokal.STATUS_POSTED.equals(other.getStatus())) {
        continue;
      }
      add(
          found,
          item(
              other.getCreatedAt(),
              TransaksiTxnCodes.labelOf(TransaksiTxnCodes.LEDGER_LOKAL),
              other.getKodeTransaksi(),
              other.getId()));
    }
  }

  private boolean hidupLebihBaru(
      String otherTable,
      Long otherId,
      Instant otherCreatedAt,
      boolean otherHidup,
      String sourceTable,
      Long sourceId,
      Instant sourceCreatedAt) {
    if (!otherHidup || otherId == null) {
      return false;
    }
    if (sourceTable.equals(otherTable) && otherId.equals(sourceId)) {
      return false;
    }
    if (otherCreatedAt == null) {
      return true;
    }
    int cmp = otherCreatedAt.compareTo(sourceCreatedAt);
    if (cmp > 0) {
      return true;
    }
    if (cmp < 0) {
      return false;
    }
    if (sourceTable.equals(otherTable)) {
      return otherId > sourceId;
    }
    // Timestamp sama lintas tabel: urutan tidak bisa dipastikan lebih lama, anggap pemblokir.
    return true;
  }

  private String homeCabangKas(TransaksiKasKasanah row) {
    if (row == null || row.getUserTransaksiId() == null) {
      return null;
    }
    UserAccount user = userAccountRepository.findById(row.getUserTransaksiId()).orElse(null);
    if (user == null) {
      return null;
    }
    return cabangTrxJurnalService.resolveHomePoster(user);
  }

  private static Instant depositoUpdated(RincianAba deposito) {
    return deposito.getUpdatedAt() != null ? deposito.getUpdatedAt() : deposito.getCreatedAt();
  }

  private static TurunanItem item(Instant createdAt, String label, String kode, Long id) {
    String tampil = label == null || label.isBlank() ? "Transaksi" : label;
    String identifier = kode == null || kode.isBlank() ? "#" + id : kode;
    return new TurunanItem(createdAt, tampil + " (" + identifier + ")", true);
  }

  private static TurunanItem itemNonReversible(Instant createdAt, String daftar, Long id) {
    String tampil = daftar == null || daftar.isBlank() ? "Transaksi #" + id : daftar;
    return new TurunanItem(createdAt, tampil, false);
  }

  private static TurunanItem itemLabelSaja(Instant createdAt, String label) {
    String tampil = label == null || label.isBlank() ? "Transaksi" : label;
    return new TurunanItem(createdAt, tampil, false);
  }

  private static void add(Map<String, TurunanItem> found, TurunanItem item) {
    found.putIfAbsent(item.daftar(), item);
  }

  private static String pesanJikaAda(Map<String, TurunanItem> found) {
    if (found.isEmpty()) {
      return null;
    }
    List<TurunanItem> items = new ArrayList<>(found.values());
    items.sort(
        Comparator.comparing(TurunanItem::createdAt, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(TurunanItem::daftar));
    List<String> daftar = items.stream().map(TurunanItem::daftar).toList();
    boolean semuaReversible = items.stream().allMatch(TurunanItem::reversibleDiHalaman);
    String suffix = semuaReversible ? MSG_SUFFIX : MSG_SUFFIX_TITIPAN_BERLAKU;
    return MSG_PREFIX + String.join(", ", daftar) + suffix;
  }

  private static <T> List<T> safe(List<T> rows) {
    return rows == null ? List.of() : rows;
  }

  private record TurunanItem(Instant createdAt, String daftar, boolean reversibleDiHalaman) {
    private TurunanItem {
      Objects.requireNonNull(daftar);
    }
  }
}
