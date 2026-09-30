package com.motokredit.transaksi.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Baris list eligible / hasil reverse. */
public record TransaksiReversalEligibleResponse(
    Long depositId,
    Long loanContractId,
    String nomorRekeningKredit,
    String nomorKontrak,
    String noReferensiInternal,
    Long debtorId,
    String debtorCif,
    String debtorNama,
    BigDecimal nominal,
    String metode,
    String keterangan,
    LocalDate tanggalSetor,
    String depositStatus,
    BigDecimal saldoTitipan,
    Instant depositCreatedAt) {}
