package com.motokredit.laporan.bdd.web.dto;

import java.time.LocalDate;
import java.util.List;

/** Respons daftar Laporan BDD — posisi tanggal tunggal (bukan rentang from/to). */
public record LaporanBddListResponse(
    LocalDate tanggalSistem,
    LocalDate posisi,
    List<LaporanBddListItemResponse> items) {}
