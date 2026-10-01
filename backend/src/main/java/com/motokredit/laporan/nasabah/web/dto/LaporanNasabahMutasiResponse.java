package com.motokredit.laporan.nasabah.web.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Mutasi terkonsolidasi per CIF.
 *
 * <p>Sumber utama: {@code JournalEntry} loan-linked. Gap diisi teller: transfer masuk (sisi
 * tujuan) dari {@code TransaksiTransfer} — jurnal hanya menandai kontrak sumber.
 *
 * <p>Saldo = running dalam periode (opening 0). Label UI: "Saldo (dalam periode)".
 */
public record LaporanNasabahMutasiResponse(
    LocalDate tanggalSistem,
    Long debiturId,
    LocalDate from,
    LocalDate to,
    List<LaporanNasabahMutasiItemDto> items) {}
