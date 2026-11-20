package com.motokredit.laporan.persediaan.web.dto;

import java.util.List;

public record LaporanPersediaanListResponse(
    String tanggalSistem, String jenis, String status, List<LaporanPersediaanListItemResponse> items) {}
