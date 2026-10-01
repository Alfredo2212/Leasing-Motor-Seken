package com.motokredit.laporan.nominatif.web.dto;

import java.math.BigDecimal;

/** Agunan COMPLETE saja (draft diabaikan). */
public record NominatifAgunanDto(
    Long id,
    String jenisKendaraan,
    String merk,
    String tipe,
    Integer tahunPembuatan,
    String nomorPolisi,
    String nomorMesin,
    String nomorRangka,
    BigDecimal nilaiTaksasi) {}
