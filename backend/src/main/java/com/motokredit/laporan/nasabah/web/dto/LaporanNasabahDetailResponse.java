package com.motokredit.laporan.nasabah.web.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Layer 2 detail nasabah (Phase 3). Mutasi belum termasuk — endpoint/array mutasi di fase
 * berikutnya.
 */
public record LaporanNasabahDetailResponse(
    LocalDate tanggalSistem,
    Long debiturId,
    LaporanNasabahIdentitasDto identitas,
    List<LaporanNasabahRekeningKreditDto> rekeningKredit) {}
