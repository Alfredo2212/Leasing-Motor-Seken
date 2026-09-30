package com.motokredit.teller.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record TellerDepositResponse(
    Long id,
    Long loanContractId,
    String nomorRekeningKredit,
    BigDecimal nominal,
    String metode,
    String keterangan,
    LocalDate tanggalSetor,
    String status,
    Long coaDebitId,
    Long coaCreditId,
    BigDecimal saldoTitipan,
    String txnCode,
    String kodeTransaksi,
    Instant createdAt) {}
