package com.motokredit.access.web.dto;

import java.math.BigDecimal;

/** NULL = kosong (bukan nol). */
public record UserLimitsDto(
    BigDecimal limitSetoran,
    BigDecimal limitPenarikan,
    BigDecimal limitPemindahbukuan,
    BigDecimal limitPendapatan,
    BigDecimal limitBiaya,
    BigDecimal limitKasKasanah,
    BigDecimal limitLedger,
    BigDecimal limitReversal,
    BigDecimal limitInventaris,
    BigDecimal limitBdd,
    BigDecimal limitPersediaan) {}
