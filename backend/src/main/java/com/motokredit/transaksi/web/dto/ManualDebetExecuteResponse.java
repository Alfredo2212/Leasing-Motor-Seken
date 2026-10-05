package com.motokredit.transaksi.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Response POST /api/proses/manual-debet/execute. */
public record ManualDebetExecuteResponse(
    LocalDate tanggalSistem,
    BigDecimal totalPotong,
    int loansProcessed,
    List<ManualDebetLoanResultResponse> loans) {}
