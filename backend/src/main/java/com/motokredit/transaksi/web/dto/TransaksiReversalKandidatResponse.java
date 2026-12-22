package com.motokredit.transaksi.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Satu posting yang cocok dengan jenis + identifier. {@code identifier} selalu unik agar create
 * tidak menebak.
 */
public record TransaksiReversalKandidatResponse(
    String jenis,
    String identifier,
    String label,
    LocalDate tanggal,
    BigDecimal nominal,
    Long sourceId,
    Long journalEntryId,
    String status) {}
