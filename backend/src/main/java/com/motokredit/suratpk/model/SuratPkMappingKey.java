package com.motokredit.suratpk.model;

import static com.motokredit.suratpk.model.SuratPkSumber.ISI_MANUAL;

import java.util.List;
import java.util.stream.Stream;

/** Satu baris pengaturan mapping. Satu pilihan bisa mengisi beberapa field sekaligus. */
public enum SuratPkMappingKey {
  ID_COS(SuratPkSumber.NO_REFERENSI, SuratPkField.ID_COS),
  /** Konstanta teks khusus klien datang dari default paket. */
  BERTEMPAT(ISI_MANUAL, List.of(SuratPkSumber.KONSTANTA), SuratPkField.BERTEMPAT),
  HARI_TANGGAL(SuratPkSumber.TANGGAL_SISTEM, SuratPkField.HARI_TANGGAL),
  JATUH_TEMPO(
      SuratPkSumber.TANGGAL_MULAI,
      SuratPkField.JATUH_TEMPO_HARI,
      SuratPkField.JATUH_TEMPO_BULAN,
      SuratPkField.JATUH_TEMPO_TAHUN),
  TELEPON(SuratPkSumber.HP_LALU_TELEPON_RUMAH, SuratPkField.TELEPON),
  ALAMAT_SEKARANG(SuratPkSumber.RUMUS_SALIN_KTP, SuratPkField.ALAMAT_SEKARANG),
  PEKERJAAN(SuratPkSumber.STATUS_PEKERJAAN, SuratPkField.PEKERJAAN),
  PENGHASILAN(SuratPkSumber.TOTAL_PENGHASILAN, SuratPkField.PENGHASILAN),
  BPKB_NAMA(SuratPkSumber.ATAS_NAMA_BPKB, SuratPkField.BPKB_NAMA),
  ADMINISTRASI(ISI_MANUAL, SuratPkField.ADMINISTRASI),
  POKOK(ISI_MANUAL, SuratPkField.POKOK),
  BUNGA(ISI_MANUAL, SuratPkField.BUNGA),
  UANG_SEWA(ISI_MANUAL, SuratPkField.UANG_SEWA),
  ADM(ISI_MANUAL, SuratPkField.ADM);

  private final SuratPkSumber bawaan;
  private final List<SuratPkSumber> pilihan;
  private final List<SuratPkField> fields;

  SuratPkMappingKey(SuratPkSumber bawaan, SuratPkField... fields) {
    this(bawaan, bawaan == ISI_MANUAL ? List.of() : List.of(bawaan), fields);
  }

  SuratPkMappingKey(SuratPkSumber bawaan, List<SuratPkSumber> otomatis, SuratPkField... fields) {
    this.bawaan = bawaan;
    this.pilihan = Stream.concat(otomatis.stream(), Stream.of(ISI_MANUAL)).toList();
    this.fields = List.of(fields);
  }

  public SuratPkSumber bawaan() {
    return bawaan;
  }

  public List<SuratPkSumber> pilihan() {
    return pilihan;
  }

  public List<SuratPkField> fields() {
    return fields;
  }
}
