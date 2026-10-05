package com.motokredit.transaksi.web.dto;

import java.math.BigDecimal;

/** Ringkasan hasil Manual Debet per kontrak. */
public record ManualDebetLoanResultResponse(
    Long loanContractId,
    String nomorRekeningKredit,
    BigDecimal totalPotong,
    boolean partial,
    boolean paidOff,
    int allocations) {}
