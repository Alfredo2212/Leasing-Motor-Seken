package com.motokredit.transaksi.web.dto;

import java.time.LocalDate;
import java.util.List;

/** Response GET /api/proses/manual-debet. */
public record ManualDebetListResponse(
    LocalDate tanggalSistem, List<ManualDebetListItemResponse> items) {}
