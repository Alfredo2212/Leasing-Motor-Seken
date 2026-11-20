package com.motokredit.laporan.transaksi.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Satu baris Layer 1 Laporan Transaksi = satu bukti ({@code kodeTransaksi}).
 *
 * <p>Status hanya {@code POSTED} atau {@code REVERSED}. {@code cif}/{@code namaNasabah}/{@code
 * norek} opsional (untuk pencarian q; null bila transaksi tanpa rekening).
 *
 * <p>{@code otorUsername} = username otor (snapshot SETUJU), atau {@code -} jika tanpa otor.
 */
public record LaporanTransaksiListItemResponse(
    String kodeTransaksi,
    Instant waktu,
    LocalDate tanggalBisnis,
    Long userId,
    String userUsername,
    String userNama,
    String otorUsername,
    String txnCode,
    String jenisLabel,
    String keterangan,
    BigDecimal nominal,
    String status,
    String cif,
    String namaNasabah,
    String norek,
    String kodeCabang) {}
