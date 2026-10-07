package com.motokredit.laporan.nasabah.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Satu baris mutasi nasabah (saldo titipan per norek).
 *
 * <p>Debet/Kredit one-sided (Kredit = masuk, Debet = keluar). {@code saldo} = running histori
 * penuh norek setelah baris ini (filter tanggal hanya memotong tampilan). Baris pertama selalu
 * {@code source = SALDO_AWAL}: saldo sebelum {@code from} (0 jika belum ada histori).
 *
 * <p>{@code noBukti} = No. Transaksi tampilan: {@code kodeTransaksi} bila ada; else slug jenis +
 * {@code mmHHddMMyy} (tanpa norek). Label UI: {@code No. Transaksi}. {@code waktu} = jam posting
 * (Asia/Jakarta di UI).
 *
 * <p>{@code source}: {@code SALDO_AWAL} | {@code JURNAL} | {@code TELLER} | {@code AUTO_DEBET}.
 */
public record LaporanNasabahMutasiItemDto(
    Long id,
    LocalDate tanggal,
    Instant waktu,
    String noBukti,
    String keteranganSistem,
    String keteranganUser,
    String norek,
    Long loanContractId,
    BigDecimal debet,
    BigDecimal kredit,
    BigDecimal nominal,
    String source,
    BigDecimal saldo) {

  public static final String SOURCE_SALDO_AWAL = "SALDO_AWAL";
}
