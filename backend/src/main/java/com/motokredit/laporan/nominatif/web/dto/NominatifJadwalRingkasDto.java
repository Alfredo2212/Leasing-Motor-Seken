package com.motokredit.laporan.nominatif.web.dto;

import java.math.BigDecimal;

/** Ringkasan jadwal angsuran (bukan tabel penuh). */
public record NominatifJadwalRingkasDto(
    int totalAngsuran,
    int lunas,
    int belumJatuhTempo,
    int jatuhTempo,
    int tunggak,
    int sebagian,
    BigDecimal angsuranPokokBulan,
    BigDecimal angsuranBungaBulan,
    BigDecimal totalAngsuranBulan,
    BigDecimal totalKewajibanAngsuran) {}
