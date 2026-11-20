package com.motokredit.bap.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class BapDtos {

  private BapDtos() {}

  public record UserOption(long id, String fullName, String username, String jabatan, String roleLabel) {}

  public record ListItem(
      long id,
      String nomorBap,
      String namaDebitur,
      Instant submittedAt,
      long submitterId,
      String submitterName,
      String nomorPolisi,
      String merkType,
      boolean aktif) {}

  public record PageResponse(List<ListItem> items, long total, int page, int size) {}

  public record Detail(
      long id,
      Long bapEdgeId,
      String nomorBap,
      boolean aktif,
      Instant submittedAt,
      Instant dicetakAt,
      long submitterId,
      String submitterName,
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
      String keteranganLainnya) {}

  public record GrupRequest(
      String nama, String kota, List<Long> anggotaUserIds, Long disetujuiKiriUserId, Long disetujuiKananUserId) {}

  public record GrupResponse(
      long id,
      String nama,
      String kota,
      List<Long> anggotaUserIds,
      long disetujuiKiriUserId,
      long disetujuiKananUserId) {}
}
