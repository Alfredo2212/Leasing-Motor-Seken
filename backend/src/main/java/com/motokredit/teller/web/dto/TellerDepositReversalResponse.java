package com.motokredit.teller.web.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record TellerDepositReversalResponse(
    Long id,
    Long depositId,
    Long loanContractId,
    BigDecimal nominal,
    String alasan,
    String status,
    Long coaDebitId,
    Long coaCreditId,
    Long otorisasiRequestId,
    BigDecimal saldoTitipan,
    Instant createdAt) {}
