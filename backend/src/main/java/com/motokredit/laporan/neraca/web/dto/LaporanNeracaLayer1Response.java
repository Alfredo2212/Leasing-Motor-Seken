package com.motokredit.laporan.neraca.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Payload Layer 1 — ringkasan neraca (anak L2 per seksi ASET / KEWAJIBAN / MODAL).
 *
 * <p>{@code balanced} / {@code selisihNeraca} memakai persamaan yang sama dengan {@code
 * NeracaService.check}: A = K + M + (P − B).
 */
public record LaporanNeracaLayer1Response(
    LocalDate tanggalSistem,
    List<LaporanNeracaRowResponse> asetRows,
    List<LaporanNeracaRowResponse> kewajibanRows,
    List<LaporanNeracaRowResponse> modalRows,
    BigDecimal labaTahunBerjalan,
    BigDecimal totalAset,
    BigDecimal totalKewajiban,
    BigDecimal totalModal,
    BigDecimal totalKewajibanDanModal,
    boolean balanced,
    BigDecimal selisihNeraca) {}
