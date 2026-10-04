package com.motokredit.laporan.labarugi.web.dto;

import java.math.BigDecimal;
import java.util.List;

/** Node hierarki COA aktif (L2→L5) pada Layer 2 Laporan Laba Rugi. */
public record LaporanLabaRugiTreeNodeResponse(
    Long coaId,
    String kode,
    String nama,
    short level,
    BigDecimal saldo,
    BigDecimal saldoPembanding,
    List<LaporanLabaRugiTreeNodeResponse> children) {}
