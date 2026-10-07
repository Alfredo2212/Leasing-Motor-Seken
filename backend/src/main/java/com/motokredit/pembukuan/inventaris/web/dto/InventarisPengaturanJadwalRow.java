package com.motokredit.pembukuan.inventaris.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Baris jadwal amor tersimpan untuk mode pengaturan Inventaris. */
public record InventarisPengaturanJadwalRow(
    int noBulan,
    LocalDate tglJatuhTempo,
    BigDecimal nominal,
    String status,
    Instant postedAt,
    Long journalEntryId) {}
