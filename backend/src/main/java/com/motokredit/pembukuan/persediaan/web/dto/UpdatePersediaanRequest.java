package com.motokredit.pembukuan.persediaan.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record UpdatePersediaanRequest(
    BigDecimal harga,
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
    Integer kuantitas,
    // Otor
    Long pengkinianAssigneeUserId,
    String pengkinianJalur,
    String pengkinianPassword,
    // Hapus foto existing (ids)
    List<Long> hapusFotoIds) {}
