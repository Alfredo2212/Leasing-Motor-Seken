package com.motokredit.laporan.inventaris.web.dto;

import java.time.LocalDate;
import java.util.List;

/** Respons daftar Laporan Inventaris — posisi tanggal tunggal (bukan rentang from/to). */
public record LaporanInventarisListResponse(
    LocalDate tanggalSistem,
    LocalDate posisi,
    String jenis,
    List<LaporanInventarisListItemResponse> items) {}
