package com.motokredit.suratpk.web.dto;

import java.time.LocalDate;
import java.util.List;

/** DTO Surat PK. */
public final class SuratPkDtos {

  private SuratPkDtos() {}

  public record KreditItem(
      Long id,
      String noReferensi,
      String nomorKontrak,
      String cif,
      String namaNasabah,
      String kodeProduk,
      String status,
      String kodeCabang) {}

  /**
   * @param agunanId agunan yang dipakai, null bila tidak ada tepat satu agunan COMPLETE
   */
  public record Detail(
      KreditItem kredit,
      LocalDate tanggalSistem,
      int jumlahAgunan,
      Long agunanId,
      List<Bagian> bagian) {}

  public record Bagian(String kode, String label, List<Field> fields) {}

  /**
   * @param nilai bentuk teks baku (angka bertitik desimal, tanggal ISO), null bila kosong
   * @param rumus true bila sel mempertahankan rumus template dan {@code nilai} adalah hasilnya
   */
  public record Field(
      String kode,
      String label,
      String sel,
      String tipe,
      String jenis,
      String nilai,
      String sumber,
      boolean rumus) {}
}
