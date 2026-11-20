package com.motokredit.laporan.persediaan.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LaporanPersediaanListItemResponse(
    Long id,
    String jenis,
    String status,
    BigDecimal harga,
    LocalDate tanggalSet,
    String ringkasan,
    String kodeCabang,
    Long coaDebetId,
    String coaDebetLabel,
    Long coaKreditId,
    String coaKreditLabel,
    Long userTransaksiId,
    String userUsername,
    String userNama,
    int jumlahFoto) {}
