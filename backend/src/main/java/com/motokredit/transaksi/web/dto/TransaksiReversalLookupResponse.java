package com.motokredit.transaksi.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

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
    Instant createdAt,
    /** Baris sumber multi-line (Ledger Lokal); kosong untuk transaksi 1:1. */
    List<TransaksiReversalLookupLineResponse> lines,
    /** Tag cabang baris debet header, bila jurnal sumber punya satu tag untuk COA debet. */
    String kodeCabangDebit,
    /** Tag cabang baris kredit header, bila jurnal sumber punya satu tag untuk COA kredit. */
    String kodeCabangKredit) {}
