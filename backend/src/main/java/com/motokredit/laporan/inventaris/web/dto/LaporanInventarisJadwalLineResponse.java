package com.motokredit.laporan.inventaris.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Baris jadwal amor tersimpan (urutan {@code noBulan}). */
public record LaporanInventarisJadwalLineResponse(
    Long id,
    int noBulan,
    LocalDate tglJatuhTempo,
    BigDecimal nominal,
    String status,
    Instant postedAt,
    Long journalEntryId) {}
