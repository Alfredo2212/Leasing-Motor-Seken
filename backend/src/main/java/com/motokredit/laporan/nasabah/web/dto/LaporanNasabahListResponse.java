package com.motokredit.laporan.nasabah.web.dto;

import java.time.LocalDate;
import java.util.List;

public record LaporanNasabahListResponse(
    LocalDate tanggalSistem, List<LaporanNasabahListItemResponse> items) {}
