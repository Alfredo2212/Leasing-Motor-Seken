package com.motokredit.laporan.neraca.web.dto;

import java.math.BigDecimal;
import java.util.List;

/** Node hierarki COA aktif (L2→L5) pada Layer 2 Laporan Neraca. */
public record LaporanNeracaTreeNodeResponse(
    Long coaId,
    String kode,
    String nama,
    short level,
    BigDecimal saldo,
    BigDecimal saldoPembanding,
    List<LaporanNeracaTreeNodeResponse> children) {}
