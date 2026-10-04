package com.motokredit.laporan.nominatif.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Satu baris jadwal hidup + nested riwayat alokasi. */
public record NominatifJadwalBerjalanBarisDto(
    Long id,
    int noAngsuran,
    LocalDate tglJatuhTempo,
    BigDecimal pokok,
    BigDecimal bunga,
    BigDecimal total,
    BigDecimal sisaPokok,
    BigDecimal sisaBunga,
    BigDecimal denda,
    int hariTunggak,
    int hariTunggakLibur,
    String status,
    boolean aktif,
    List<NominatifAngsuranRiwayatDto> riwayat) {}
