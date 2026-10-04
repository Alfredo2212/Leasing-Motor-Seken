package com.motokredit.laporan.labarugi.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Payload Layer 1 — ringkasan laba rugi (anak L2 per seksi PENDAPATAN / BEBAN).
 *
 * <p>{@code labaRugiTahunBerjalan} = {@code totalPendapatan} − {@code totalBeban}, dihitung atas
 * posisi {@code periode}. Field {@code *Pembanding} diisi hanya jika query {@code pembanding} ada.
 */
public record LaporanLabaRugiLayer1Response(
    LocalDate tanggalSistem,
    LocalDate periode,
    LocalDate pembanding,
    List<LaporanLabaRugiRowResponse> pendapatanRows,
    List<LaporanLabaRugiRowResponse> bebanRows,
    BigDecimal totalPendapatan,
    BigDecimal totalPendapatanPembanding,
    BigDecimal totalBeban,
    BigDecimal totalBebanPembanding,
    BigDecimal labaRugiTahunBerjalan,
    BigDecimal labaRugiTahunBerjalanPembanding) {}
