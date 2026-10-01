package com.motokredit.laporan.agunan.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Detail read-only Laporan Agunan (hanya COMPLETE). Field agunan + norek ringkas; tanpa kartu
 * Data Kredit / Data Nasabah.
 */
public record LaporanAgunanDetailResponse(
    Long id,
    String status,
    String nomorRekeningKredit,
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
    BigDecimal nilaiTaksasi,
    String keterangan,
    List<LaporanAgunanFotoItemResponse> foto,
    Instant createdAt,
    Instant updatedAt) {}
