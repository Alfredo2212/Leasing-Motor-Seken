package com.motokredit.laporan.kaskasanah.web.dto;

import java.util.List;

public record LaporanKasKasanahListResponse(
    String tanggalSistem,
    String from,
    String to,
    String cabangFilter,
    List<LaporanKasKasanahListItemResponse> items,
    List<LaporanKasKasanahPosisiHarianResponse> posisiHarian) {}
