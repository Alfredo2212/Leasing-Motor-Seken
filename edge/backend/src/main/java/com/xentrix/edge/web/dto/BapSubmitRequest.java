package com.xentrix.edge.web.dto;

/** Field teks §1.5. Hanya namaDebitur wajib. String kosong = tidak diisi. */
public record BapSubmitRequest(
    String namaDebitur,
    String jenisKendaraan,
    String merk,
    String type,
    String tahunPembuatan,
    String nomorPolisi,
    String nomorMesin,
    String nomorRangka,
    String warna,
    String nomorStnk,
    String tanggalBerlakuStnkMulai,
    String tanggalBerlakuStnkAkhir,
    String bpkbAtasNama,
    String bpkbNomor,
    String bpkbTanggalDikeluarkan,
    String pemilik,
    String nilaiTaksasiHargaPasar,
    String nilaiTaksasiInternet,
    String nilaiTaksasiShowroom,
    String namaShowroom,
    String nilaiTaksasiPenjual,
    String keteranganLainnya) {}
