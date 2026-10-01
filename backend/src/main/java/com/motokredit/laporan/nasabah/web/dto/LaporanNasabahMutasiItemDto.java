package com.motokredit.laporan.nasabah.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Satu baris mutasi nasabah.
 *
 * <p>Debet/Kredit one-sided (statement style). {@code saldo} = running balance dalam periode
 * filter (lihat {@link com.motokredit.laporan.nasabah.service.LaporanNasabahService#mutasi}).
 *
 * <p>{@code source}: {@code JURNAL} atau {@code TELLER} (saat ini hanya transfer masuk).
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
