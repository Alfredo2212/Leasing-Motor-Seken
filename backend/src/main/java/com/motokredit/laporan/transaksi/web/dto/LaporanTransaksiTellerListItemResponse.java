package com.motokredit.laporan.transaksi.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Satu baris Layer 1 Laporan Transaksi Teller = satu bukti ({@code kodeTransaksi}).
 *
 * <p>Status hanya {@code POSTED} atau {@code REVERSED}. {@code cif}/{@code namaNasabah}/{@code
 * norek} opsional (untuk pencarian q; null bila transaksi tanpa rekening).
 */
public record LaporanTransaksiTellerListItemResponse(
    String kodeTransaksi,
    Instant waktu,
    LocalDate tanggalBisnis,
    Long userId,
    String userUsername,
    String userNama,
    String txnCode,
    String jenisLabel,
    String keterangan,
    BigDecimal nominal,
    String status,
    String cif,
    String namaNasabah,
    String norek) {}
