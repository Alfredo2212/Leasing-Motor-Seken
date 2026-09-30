package com.motokredit.teller.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record TellerTransferResponse(
    Long id,
    Long loanContractIdSumber,
    Long loanContractIdTujuan,
    String nomorRekeningSumber,
    String nomorRekeningTujuan,
    BigDecimal nominal,
    String keterangan,
    LocalDate tanggalTransfer,
    String status,
    Long coaTitipanId,
    BigDecimal saldoTitipanSumber,
    BigDecimal saldoTitipanTujuan,
    String txnCode,
    String kodeTransaksi,
    Instant createdAt) {}
