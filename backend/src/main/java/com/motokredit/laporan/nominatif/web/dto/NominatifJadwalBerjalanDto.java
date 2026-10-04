package com.motokredit.laporan.nominatif.web.dto;

import java.util.List;

/** Jadwal angsuran hidup untuk detail nominatif (full tenor + nested history). */
public record NominatifJadwalBerjalanDto(
    NominatifJadwalBerjalanPosisiDto posisi, List<NominatifJadwalBerjalanBarisDto> baris) {}
