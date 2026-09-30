package com.motokredit.transaksi.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record TransaksiEarlyPayoffResponse(
    Long id,
    Long loanContractId,
    String nomorRekeningKredit,
    String modeBunga,
    BigDecimal penaltyPct,
    BigDecimal pokokComponent,
    BigDecimal bungaComponent,
    BigDecimal dasarPenalty,
    BigDecimal penaltyAmount,
    BigDecimal dendaComponent,
    BigDecimal total,
    BigDecimal saldoTitipanSaatAju,
    LocalDate tanggalSistem,
    String status,
    Long otorisasiRequestId,
    BigDecimal saldoTitipan,
    Instant createdAt) {}
