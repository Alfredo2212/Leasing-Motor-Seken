package com.motokredit.laporan.nasabah.web.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Mutasi saldo titipan per satu norek kredit.
 *
 * <p>Sumber: line jurnal COA titipan + patch transfer masuk/reversal tujuan + auto debet.
 * Saldo = running histori penuh; filter tanggal hanya memotong baris tampilan. Baris pertama
 * items = Saldo Awal (saldo sebelum {@code from}).
 */
public record LaporanNasabahMutasiResponse(
    LocalDate tanggalSistem,
    Long debiturId,
    LocalDate from,
    LocalDate to,
    List<LaporanNasabahMutasiItemDto> items) {}
