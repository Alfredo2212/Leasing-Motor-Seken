package com.motokredit.transaksi.service;

import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.pembukuan.persediaan.domain.PersediaanStatus;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanRepository;
import com.motokredit.pembukuan.rincianaba.domain.RincianAba;
import com.motokredit.pembukuan.rincianaba.service.RincianAbaService;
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
import com.motokredit.transaksi.repo.TransaksiTransferRepository;
import com.motokredit.transaksi.repo.TransaksiWithdrawalRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gate turunan Phase R3. Pemeriksa dipisah per {@code source_table}. Transaksi {@code REVERSED}
 * tidak memblokir. Reverse {@code MENUNGGU_OTOR} pada sumber lain tidak mengubah status sumber itu,
 * jadi sumber yang masih POSTED tetap dihitung hidup.
 *
 * <p>Cakupan teller v1: transaksi titipan POSTED yang lebih baru pada kontrak yang sama. Urutan
 * memakai {@code created_at}; jika timestamp sama pada tabel yang sama, id lebih besar dianggap
 * lebih baru.
 */
@Service
public class TransaksiReversalTurunanService {

  public static final String MSG_PREFIX =
      "Tidak dapat di-reversal karena masih ada transaksi lanjutan: ";
  public static final String MSG_SUFFIX = ". Reverse dulu transaksi lanjutan.";
  public static final String MSG_URUTAN_TIDAK_PASTI =
      "Tidak dapat di-reversal: urutan transaksi sumber tidak dapat ditentukan.";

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
      CabangTrxJurnalService cabangTrxJurnalService) {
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
    return new TurunanItem(createdAt, tampil + " (" + identifier + ")");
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
    return MSG_PREFIX + String.join(", ", daftar) + MSG_SUFFIX;
  }

  private static <T> List<T> safe(List<T> rows) {
    return rows == null ? List.of() : rows;
  }

  private record TurunanItem(Instant createdAt, String daftar) {}
}
