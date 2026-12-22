package com.motokredit.laporan.kaskasanah.web.dto;

import java.math.BigDecimal;
import java.util.List;

public record LaporanKasKasanahListItemResponse(
    Long id,
    String kodeTransaksi,
    String tanggalTransaksi,
    String waktu,
    String jenis,
    String jenisLabel,
    String txnCode,
    BigDecimal nominal,
    String keterangan,
    String status,
    String kodeCabang,
    Long userId,
    String userUsername,
    String userNama,
    String otorUsername,
    List<LaporanKasKasanahDenominasiItemResponse> denominasi) {}
