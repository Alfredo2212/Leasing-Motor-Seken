package com.motokredit.laporan.nasabah.web.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Mutasi terkonsolidasi per CIF (Phase 5 v1).
 *
 * <p>Sumber: {@code JournalEntry} dengan {@code loanContractId} milik debitur. Saldo running
 * belum diisi. Gap: transfer masuk (sisi tujuan) tidak muncul karena header jurnal hanya
 * menandai kontrak sumber.
 */
public record LaporanNasabahMutasiResponse(
    LocalDate tanggalSistem,
    Long debiturId,
    LocalDate from,
    LocalDate to,
    List<LaporanNasabahMutasiItemDto> items) {}
