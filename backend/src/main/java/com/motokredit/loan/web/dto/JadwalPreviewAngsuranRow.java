package com.motokredit.loan.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Satu baris estimasi angsuran (tidak dipersist). */
public record JadwalPreviewAngsuranRow(
    int noAngsuran,
    LocalDate tglJatuhTempo,
    BigDecimal pokok,
    BigDecimal bunga,
    BigDecimal total,
    /** Sisa pokok setelah angsuran ke-n (untuk tampilan mirip jadwal resmi). */
    BigDecimal sisaPokokSetelah,
    String statusLabel) {}
