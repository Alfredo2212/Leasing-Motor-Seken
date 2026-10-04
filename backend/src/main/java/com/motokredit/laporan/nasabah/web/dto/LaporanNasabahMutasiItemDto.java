package com.motokredit.laporan.nasabah.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Satu baris mutasi nasabah (saldo titipan per norek).
 *
 * <p>Debet/Kredit one-sided (Kredit = masuk, Debet = keluar). {@code saldo} = running histori
 * penuh norek setelah baris ini (filter tanggal hanya memotong tampilan).
 *
 * <p>{@code source}: {@code JURNAL} | {@code TELLER} | {@code AUTO_DEBET}.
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
