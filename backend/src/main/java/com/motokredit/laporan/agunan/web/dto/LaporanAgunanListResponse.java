package com.motokredit.laporan.agunan.web.dto;

import java.time.LocalDate;
import java.util.List;

public record LaporanAgunanListResponse(
    LocalDate tanggalSistem, List<LaporanAgunanListItemResponse> items) {}
