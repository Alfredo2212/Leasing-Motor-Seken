package com.xentrix.edge.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record EdgeBapExportResponse(List<Batch> batches) {

  public record FileItem(long id, String originalName, String sha256, long sizeBytes) {}

  public record Batch(
      long id,
      long coreUserId,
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
      LocalDate tanggalBerlakuStnkMulai,
      LocalDate tanggalBerlakuStnkAkhir,
      String bpkbAtasNama,
      String bpkbNomor,
      LocalDate bpkbTanggalDikeluarkan,
      String pemilik,
      BigDecimal nilaiTaksasiHargaPasar,
      BigDecimal nilaiTaksasiInternet,
      BigDecimal nilaiTaksasiShowroom,
      String namaShowroom,
      BigDecimal nilaiTaksasiPenjual,
      String keteranganLainnya,
      Instant submittedAt,
      String syncStatus,
      int autoRetryCount,
      List<FileItem> files) {}
}
