package com.motokredit.laporan.bdd.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Baris jadwal amor tersimpan (urutan {@code noBulan}). */
public record LaporanBddJadwalLineResponse(
    Long id,
    int noBulan,
    LocalDate tglJatuhTempo,
    BigDecimal nominal,
    String status,
    Instant postedAt,
    Long journalEntryId) {}
