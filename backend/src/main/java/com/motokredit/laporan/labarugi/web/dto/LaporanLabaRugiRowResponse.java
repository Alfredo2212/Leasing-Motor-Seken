package com.motokredit.laporan.labarugi.web.dto;

import java.math.BigDecimal;

/** Baris L2 (anak langsung root) pada Layer 1 Laporan Laba Rugi. */
public record LaporanLabaRugiRowResponse(
    Long coaId,
    String kode,
    String nama,
    short level,
    BigDecimal saldo,
    BigDecimal saldoPembanding) {}
