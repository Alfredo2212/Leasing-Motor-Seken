package com.motokredit.access.web.dto;

import java.math.BigDecimal;

/** NULL = kosong (bukan nol). */
public record UserLimitsDto(BigDecimal limitTeller, BigDecimal limitReversal) {
}
