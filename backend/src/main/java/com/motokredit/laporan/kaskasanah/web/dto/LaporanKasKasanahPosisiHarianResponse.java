package com.motokredit.laporan.kaskasanah.web.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Posisi vault per tanggal dalam range.
 *
 * <p>{@code sumber}: {@code LIVE} (tanggal sistem), {@code SNAPSHOT} (hari EOD), {@code MISSING}
 * (snapshot tidak ada / tanggal di masa depan).
 */
public record LaporanKasKasanahPosisiHarianResponse(
    String tanggal,
    String sumber,
    String warning,
    BigDecimal totalRupiah,
    List<LaporanKasKasanahDenominasiItemResponse> pecahan) {}
