package com.motokredit.laporan.bdd.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Agregat jadwal amor per dokumen BDD (JTO + progress POSTED). */
public record LaporanBddProgressRow(
    Long transaksiBddId,
    LocalDate jtoAwal,
    LocalDate jtoAkhir,
    long bulanKe,
    BigDecimal sudahDiamor) {}
