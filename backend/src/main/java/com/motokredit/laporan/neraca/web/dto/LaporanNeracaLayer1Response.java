package com.motokredit.laporan.neraca.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Payload Layer 1 — ringkasan neraca (anak L2 per seksi ASET / KEWAJIBAN / MODAL).
 *
 * <p>{@code balanced} / {@code selisihNeraca} memakai persamaan yang sama dengan {@code
 * NeracaService.check}: A = K + M + (P − B), dihitung atas posisi {@code periode}.
 *
 * <p>Mode {@code 000}: total aset/kewajiban sudah memuat {@code sisaRakAktiva} / {@code
 * sisaRakPassiva} (satu sisi 0 bila klop, sisi yang menang membawa selisih). Leaf RAK di pohon
 * bernilai 0.
 *
 * <p>Field {@code *Pembanding} diisi hanya jika query {@code pembanding} ada; selain itu {@code
 * null}.
 */
public record LaporanNeracaLayer1Response(
    LocalDate tanggalSistem,
    LocalDate periode,
    LocalDate pembanding,
    List<LaporanNeracaRowResponse> asetRows,
    List<LaporanNeracaRowResponse> kewajibanRows,
    List<LaporanNeracaRowResponse> modalRows,
    BigDecimal labaTahunBerjalan,
    BigDecimal labaTahunBerjalanPembanding,
    BigDecimal totalAset,
    BigDecimal totalAsetPembanding,
    BigDecimal totalKewajiban,
    BigDecimal totalKewajibanPembanding,
    BigDecimal totalModal,
    BigDecimal totalModalPembanding,
    BigDecimal totalKewajibanDanModal,
    BigDecimal totalKewajibanDanModalPembanding,
    boolean balanced,
    BigDecimal selisihNeraca,
    BigDecimal sisaRakAktiva,
    BigDecimal sisaRakAktivaPembanding,
    BigDecimal sisaRakPassiva,
    BigDecimal sisaRakPassivaPembanding) {}
