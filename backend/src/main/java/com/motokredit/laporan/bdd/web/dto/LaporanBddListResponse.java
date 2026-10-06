package com.motokredit.laporan.bdd.web.dto;

import java.time.LocalDate;
import java.util.List;

public record LaporanBddListResponse(
    LocalDate tanggalSistem,
    LocalDate from,
    LocalDate to,
    List<LaporanBddListItemResponse> items) {}
