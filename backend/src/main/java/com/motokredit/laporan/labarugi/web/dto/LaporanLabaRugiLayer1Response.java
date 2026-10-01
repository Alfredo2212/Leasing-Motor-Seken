package com.motokredit.laporan.labarugi.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Payload Layer 1 — ringkasan laba rugi (anak L2 per seksi PENDAPATAN / BEBAN).
 *
 * <p>{@code labaRugiTahunBerjalan} = {@code totalPendapatan} − {@code totalBeban}.
 */
public record LaporanLabaRugiLayer1Response(
    LocalDate tanggalSistem,
    List<LaporanLabaRugiRowResponse> pendapatanRows,
    List<LaporanLabaRugiRowResponse> bebanRows,
    BigDecimal totalPendapatan,
    BigDecimal totalBeban,
    BigDecimal labaRugiTahunBerjalan) {}
