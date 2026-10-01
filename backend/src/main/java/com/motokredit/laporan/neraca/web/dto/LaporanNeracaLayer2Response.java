package com.motokredit.laporan.neraca.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Payload Layer 2 — pohon COA aktif di bawah root seksi.
 *
 * <p>{@code labaTahunBerjalan} hanya diisi untuk seksi {@code modal}; selain itu {@code null}.
 */
public record LaporanNeracaLayer2Response(
    LocalDate tanggalSistem,
    String section,
    Long rootCoaId,
    String rootKode,
    String rootNama,
    List<LaporanNeracaTreeNodeResponse> tree,
    BigDecimal totalSaldo,
    BigDecimal labaTahunBerjalan) {}
