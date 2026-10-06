package com.motokredit.laporan.inventaris.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Agregat jadwal amor per dokumen (JTO + progress POSTED). */
public record LaporanInventarisProgressRow(
    Long transaksiInventarisId,
    LocalDate jtoAwal,
    LocalDate jtoAkhir,
    long bulanKe,
    BigDecimal sudahDiamor) {}
