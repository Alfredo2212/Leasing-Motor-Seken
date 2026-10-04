package com.motokredit.accounting.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record JournalEntryResponse(
    Long id,
    LocalDate businessDate,
    String eventType,
    /** Kode transaksi / no bukti (selaras mutasi nasabah); fallback slug jenis + stempel waktu. */
    String kodeTransaksi,
    String keterangan,
    String keteranganTeller,
    String sourceType,
    Long sourceId,
    Long loanContractId,
    Long eodRunId,
    Instant createdAt,
    List<JournalLineResponse> lines) {}
