package com.motokredit.access.web.dto;

import java.math.BigDecimal;

public record UpdateLimitsRequest(BigDecimal limitTeller, BigDecimal limitReversal) {
}
