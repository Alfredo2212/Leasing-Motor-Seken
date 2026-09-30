package com.motokredit.transaksi.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Detail verbose transaksi sumber untuk preview reversal. */
public record TransaksiReversalLookupResponse(
    String kodeTransaksi,
    String txnCode,
    String txnLabel,
    String sourceTable,
    Long sourceId,
    String status,
    LocalDate tanggalTransaksi,
    BigDecimal nominal,
    String keterangan,
    Long userTransaksiId,
    String channelOrMetode,
    String nomorRekening,
    String nomorRekeningSumber,
    String nomorRekeningTujuan,
    Long coaDebitId,
    Long coaCreditId,
    Long loanContractId,
    String nomorKontrak,
    String debtorCif,
    String debtorNama,
    boolean eligible,
    String ineligibleReason,
    Instant createdAt) {}
