package com.motokredit.laporan.transaksi.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Proyeksi JPQL internal (tanpa {@code jenisLabel}); service mengisi label dari {@code
 * TransaksiTxnCodes} dan username otor dari snapshot SETUJU.
 */
public record LaporanTransaksiListRow(
    String kodeTransaksi,
    Instant waktu,
    LocalDate tanggalBisnis,
    Long userId,
    String userUsername,
    String userNama,
    String txnCode,
    String keterangan,
    BigDecimal nominal,
    String status,
    String cif,
    String namaNasabah,
    String norek,
    Long otorisasiRequestId) {}
