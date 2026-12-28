package com.motokredit.printvalidasi;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Header slip validasi transaksi. {@code baris2} sudah siap cetak (rekening/nama atau keterangan).
 * {@code otorUsername} = {@code "-"} jika tanpa otor.
 */
public record PrintValidasiHeader(
    String noTransaksi,
    String jenisLabel,
    LocalDate tanggalBisnis,
    Instant waktu,
    BigDecimal nominal,
    String baris2,
    String userUsername,
    String otorUsername) {}
