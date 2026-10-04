package com.motokredit.laporan.labarugi.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Payload Layer 2 — pohon COA aktif di bawah root seksi (pendapatan | beban).
 *
 * <p>Tidak ada baris sintetis LABA RUGI TAHUN BERJALAN (hanya di Layer 1). Field pembanding diisi
 * hanya jika query {@code pembanding} ada.
 */
public record LaporanLabaRugiLayer2Response(
    LocalDate tanggalSistem,
    LocalDate periode,
    LocalDate pembanding,
    String section,
    Long rootCoaId,
    String rootKode,
    String rootNama,
    List<LaporanLabaRugiTreeNodeResponse> tree,
    BigDecimal totalSaldo,
    BigDecimal totalSaldoPembanding) {}
