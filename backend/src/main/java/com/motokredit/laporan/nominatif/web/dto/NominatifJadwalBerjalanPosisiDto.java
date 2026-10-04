package com.motokredit.laporan.nominatif.web.dto;

import java.time.LocalDate;

/** Posisi angsuran aktif (next unpaid / arrears) pada tanggal sistem. */
public record NominatifJadwalBerjalanPosisiDto(
    Integer noAngsuranAktif,
    String statusAktif,
    LocalDate tglJatuhTempoAktif,
    String ringkas) {}
