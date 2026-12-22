package com.motokredit.laporan.kaskasanah.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Projection JPQL list transaksi Kas Kasanah untuk laporan. */
public record LaporanKasKasanahListRow(
    Long id,
    String kodeTransaksi,
    LocalDate tanggalTransaksi,
    Instant createdAt,
    String jenis,
    String txnCode,
    BigDecimal nominal,
    String keterangan,
    String status,
    String kodeCabang,
    Long userTransaksiId,
    String userUsername,
    String userNama,
    Long otorisasiRequestId) {}
