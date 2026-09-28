package com.motokredit.accounting.web.dto;

import java.math.BigDecimal;

public record NeracaCheckResponse(
    BigDecimal totalAset,
    BigDecimal kewajiban,
    BigDecimal modal,
    BigDecimal pendapatan,
    BigDecimal beban,
    BigDecimal modalEfektif,
    BigDecimal selisih,
    boolean balanced) {}
