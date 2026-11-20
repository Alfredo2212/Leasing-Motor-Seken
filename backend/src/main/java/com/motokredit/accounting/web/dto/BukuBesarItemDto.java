package com.motokredit.accounting.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Satu baris Buku Besar: Saldo Awal atau mutasi journal line.
 *
 * <p>{@code noBukti} = No. Transaksi tampilan ({@code kodeTransaksi} atau fallback slug).
 *
 * <p>{@code createdByUsername} / {@code authorizedByUsername} mengikuti {@link
 * com.motokredit.accounting.service.JurnalAttributionHelper} ({@code SISTEM} / {@code -}).
 */
public record BukuBesarItemDto(
    String jenisBaris,
    Long journalLineId,
    LocalDate tanggal,
    Instant createdAt,
    String noBukti,
    Long createdByUserId,
    String createdByUsername,
    Long authorizedByUserId,
    String authorizedByUsername,
    String keteranganSistem,
    String keteranganUser,
    BigDecimal debet,
    BigDecimal kredit,
    BigDecimal saldoRunning,
    String eventType,
    String sourceType,
    String kodeCabang) {

  public static final String JENIS_SALDO_AWAL = "SALDO_AWAL";
  public static final String JENIS_MUTASI = "MUTASI";
}
