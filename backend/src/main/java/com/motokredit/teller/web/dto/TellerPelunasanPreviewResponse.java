package com.motokredit.teller.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record TellerPelunasanPreviewResponse(
    Long loanContractId,
    String nomorRekeningKredit,
    String nomorKontrak,
    String noReferensiInternal,
    Long debtorId,
    String debtorCif,
    String debtorNama,
    String loanStatus,
    BigDecimal saldoTitipan,
    LocalDate tanggalSistem,
    String modeBunga,
    BigDecimal penaltyPctDefault,
    BigDecimal penaltyPct,
    LocalDate cutoffJto,
    Integer n,
    Integer N,
    BigDecimal pokokComponent,
    BigDecimal bungaComponent,
    BigDecimal dasarPenalty,
    BigDecimal penaltyAmount,
    BigDecimal dendaComponent,
    BigDecimal total,
    boolean saldoCukup,
    List<TellerPelunasanLineResponse> jadwal) {}
