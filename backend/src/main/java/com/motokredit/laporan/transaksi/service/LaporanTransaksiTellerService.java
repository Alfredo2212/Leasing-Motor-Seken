package com.motokredit.laporan.transaksi.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.transaksi.repo.LaporanTransaksiTellerRepository;
import com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiTellerListItemResponse;
import com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiTellerListResponse;
import com.motokredit.laporan.transaksi.web.dto.LaporanTransaksiTellerListRow;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LaporanTransaksiTellerService {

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

  private final LaporanTransaksiTellerRepository repository;
  private final SystemDateService systemDateService;

  public LaporanTransaksiTellerService(
      LaporanTransaksiTellerRepository repository, SystemDateService systemDateService) {
    this.repository = repository;
    this.systemDateService = systemDateService;
  }

  /**
   * Layer 1: daftar bukti transaksi teller (XX 01–15). Default {@code from}/{@code to} = tanggal
   * sistem. Semua user (bukan hanya milik sendiri) bila menu diizinkan.
   */
  @Transactional(readOnly = true)
  public LaporanTransaksiTellerListResponse list(
      LocalDate from, LocalDate to, Long userId, String txnCode, String q) {
    LocalDate tanggalSistem = systemDateService.current();
    LocalDate rangeFrom = from != null ? from : tanggalSistem;
    LocalDate rangeTo = to != null ? to : tanggalSistem;
    if (rangeFrom.isAfter(rangeTo)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Tanggal dari tidak boleh setelah tanggal sampai.");
    }

    String txn = blankToNull(txnCode);
    String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
    boolean qBlank = needle.isEmpty();
    String like = qBlank ? "%" : "%" + needle + "%";

    List<LaporanTransaksiTellerListRow> rows = new ArrayList<>();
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

    List<LaporanTransaksiTellerListItemResponse> items =
        rows.stream()
            .map(this::toItem)
            .sorted(
                Comparator.comparing(
                        LaporanTransaksiTellerListItemResponse::waktu,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(
                        LaporanTransaksiTellerListItemResponse::tanggalBisnis,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(
                        LaporanTransaksiTellerListItemResponse::kodeTransaksi,
                        Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();

    return new LaporanTransaksiTellerListResponse(tanggalSistem, rangeFrom, rangeTo, items);
  }

  private LaporanTransaksiTellerListItemResponse toItem(LaporanTransaksiTellerListRow row) {
    return new LaporanTransaksiTellerListItemResponse(
        row.kodeTransaksi(),
        row.waktu(),
        row.tanggalBisnis(),
        row.userId(),
        row.userUsername(),
        row.userNama(),
        row.txnCode(),
        TransaksiTxnCodes.labelOf(row.txnCode()),
        row.keterangan(),
        row.nominal(),
        row.status(),
        row.cif(),
        row.namaNasabah(),
        row.norek());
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
}
