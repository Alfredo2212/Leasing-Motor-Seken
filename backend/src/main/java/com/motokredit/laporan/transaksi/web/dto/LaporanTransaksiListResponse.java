package com.motokredit.laporan.transaksi.web.dto;

import java.time.LocalDate;
import java.util.List;

public record LaporanTransaksiListResponse(
    LocalDate tanggalSistem,
    LocalDate from,
    LocalDate to,
    List<LaporanTransaksiListItemResponse> items) {}
