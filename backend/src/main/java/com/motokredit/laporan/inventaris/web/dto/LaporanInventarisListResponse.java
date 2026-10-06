package com.motokredit.laporan.inventaris.web.dto;

import java.time.LocalDate;
import java.util.List;

public record LaporanInventarisListResponse(
    LocalDate tanggalSistem,
    LocalDate from,
    LocalDate to,
    String jenis,
    List<LaporanInventarisListItemResponse> items) {}
