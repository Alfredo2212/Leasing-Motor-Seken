package com.motokredit.transaksi.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record TransaksiPelunasanPreviewResponse(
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
    String modePenalty,
    BigDecimal penaltyPctDefault,
    BigDecimal penaltyPct,
    LocalDate cutoffJto,
    Integer n,
    Integer N,
    BigDecimal pokokComponent,
    BigDecimal sisaPokokEf,
    BigDecimal bungaComponent,
    BigDecimal maxBungaComponent,
    BigDecimal dasarPenalty,
    BigDecimal penaltyAmount,
    BigDecimal dendaComponent,
    BigDecimal maxDendaComponent,
    BigDecimal total,
    boolean saldoCukup,
    List<TransaksiPelunasanLineResponse> jadwal) {}
