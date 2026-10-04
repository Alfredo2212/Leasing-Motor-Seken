package com.motokredit.laporan.neraca.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Payload Layer 2 — pohon COA aktif di bawah root seksi.
 *
 * <p>{@code labaTahunBerjalan} / {@code labaTahunBerjalanPembanding} hanya diisi untuk seksi {@code
 * modal}; selain itu {@code null}. Field pembanding diisi hanya jika query {@code pembanding} ada.
 */
public record LaporanNeracaLayer2Response(
    LocalDate tanggalSistem,
    LocalDate periode,
    LocalDate pembanding,
    String section,
    Long rootCoaId,
    String rootKode,
    String rootNama,
    List<LaporanNeracaTreeNodeResponse> tree,
    BigDecimal totalSaldo,
    BigDecimal totalSaldoPembanding,
    BigDecimal labaTahunBerjalan,
    BigDecimal labaTahunBerjalanPembanding) {}
