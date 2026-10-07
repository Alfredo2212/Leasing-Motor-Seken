package com.motokredit.accounting.web.dto;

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
    /** User pengolah; null → tampil {@code SISTEM}. */
    Long createdByUserId,
    /** Username login pengolah, atau {@code SISTEM} jika null/tidak ada. */
    String createdByUsername,
    /** User otor; null jika tanpa otorisasi. */
    Long authorizedByUserId,
    /** Username login otor, atau {@code -} jika null / jurnal sistem. */
    String authorizedByUsername,
    List<JournalLineResponse> lines) {}
