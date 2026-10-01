package com.motokredit.laporan.nasabah.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Satu baris mutasi nasabah (Phase 5 v1 — sumber {@code JURNAL}).
 *
 * <p>{@code saldo} sengaja null: running balance belum dihitung di fase ini.
 */
public record LaporanNasabahMutasiItemDto(
    Long id,
    LocalDate tanggal,
    String noBukti,
    String jenis,
    String keterangan,
    String norek,
    Long loanContractId,
    BigDecimal debet,
    BigDecimal kredit,
    BigDecimal nominal,
    String source,
    BigDecimal saldo) {}
