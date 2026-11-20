package com.motokredit.pembukuan.persediaan.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreatePersediaanRequest(
    String jenis,
    BigDecimal harga,
    Long coaDebetId,
    Long coaKreditId,
    // Kendaraan
    String jenisKendaraan,
    String merk,
    String tipe,
    Integer tahunPembuatan,
    String nomorPolisi,
    String nomorMesin,
    String nomorRangka,
    String warna,
    String stnkNomor,
    LocalDate stnkBerlakuMulai,
    LocalDate stnkBerlakuSampai,
    String bpkbAtasNama,
    String bpkbNomor,
    LocalDate bpkbTanggalDikeluarkan,
    String bpkbPemilik,
    String keterangan,
    // Lainnya
    String nama,
    Integer kuantitas) {}
