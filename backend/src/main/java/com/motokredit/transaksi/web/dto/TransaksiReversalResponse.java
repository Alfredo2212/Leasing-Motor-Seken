package com.motokredit.transaksi.web.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record TransaksiReversalResponse(
    Long id,
    String txnCode,
    String kodeTransaksi,
    String sourceTxnCode,
    String sourceTable,
    Long sourceId,
    String sourceKodeTransaksi,
    Long loanContractId,
    BigDecimal nominal,
    String alasan,
    String status,
    Long coaDebitId,
    Long coaCreditId,
    Long otorisasiRequestId,
    Instant createdAt) {}
