package com.motokredit.access.web.dto;

import java.math.BigDecimal;

public record UpdateLimitsRequest(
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
