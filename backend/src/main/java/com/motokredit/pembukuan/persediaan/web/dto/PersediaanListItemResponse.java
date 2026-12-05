package com.motokredit.pembukuan.persediaan.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PersediaanListItemResponse(
    Long id,
    String jenis,
    String status,
    BigDecimal harga,
    LocalDate tanggalSet,
    String ringkasan,
    String kodeCabang,
    int jumlahFoto,
    Integer kuantitas) {}
