package com.motokredit.laporan.nominatif.web.dto;

import java.time.LocalDate;
import java.util.List;

public record NominatifListResponse(
    LocalDate tanggalSistem,
    List<NominatifListItemResponse> items,
    LocalDate posisi,
    LocalDate tanggalTutupBuku) {}
