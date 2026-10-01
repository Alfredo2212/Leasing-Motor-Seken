package com.motokredit.laporan.transaksi.web.dto;

import java.time.LocalDate;
import java.util.List;

public record LaporanTransaksiTellerListResponse(
    LocalDate tanggalSistem,
    LocalDate from,
    LocalDate to,
    List<LaporanTransaksiTellerListItemResponse> items) {}
