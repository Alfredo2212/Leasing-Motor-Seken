package com.motokredit.suratpk.model;

import static com.motokredit.suratpk.model.SuratPkSumber.ISI_MANUAL;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Satu baris pengaturan mapping. Satu pilihan bisa mengisi beberapa field sekaligus. Nama
 * konstanta disimpan di database, jadi jangan diganti.
 */
public enum SuratPkMappingKey {
  ID_COS(
      SuratPkSumber.NO_REFERENSI,
      List.of(
          SuratPkSumber.NO_REFERENSI,
          SuratPkSumber.NO_KONTRAK,
          SuratPkSumber.NO_REKENING,
          SuratPkSumber.CIF),
      SuratPkField.ID_COS),
  /** Konstanta teks khusus klien datang dari default paket. */
  BERTEMPAT(
      ISI_MANUAL,
      List.of(SuratPkSumber.KONSTANTA, SuratPkSumber.NAMA_CABANG),
      SuratPkField.BERTEMPAT),
  HARI_TANGGAL(SuratPkSumber.TANGGAL_SISTEM, SuratPkField.HARI_TANGGAL),
  JATUH_TEMPO(
      SuratPkSumber.TANGGAL_MULAI,
      SuratPkField.JATUH_TEMPO_HARI,
      SuratPkField.JATUH_TEMPO_BULAN,
      SuratPkField.JATUH_TEMPO_TAHUN),
  TELEPON(
      SuratPkSumber.HP_LALU_TELEPON_RUMAH,
      List.of(SuratPkSumber.HP, SuratPkSumber.TELEPON_RUMAH, SuratPkSumber.HP_LALU_TELEPON_RUMAH),
      SuratPkField.TELEPON),
  ALAMAT_SEKARANG(
      SuratPkSumber.RUMUS_SALIN_KTP,
      List.of(SuratPkSumber.RUMUS_SALIN_KTP, SuratPkSumber.DOMISILI_JIKA_BEDA),
      SuratPkField.ALAMAT_SEKARANG),
  PEKERJAAN(
      SuratPkSumber.STATUS_PEKERJAAN,
      List.of(
          SuratPkSumber.STATUS_PEKERJAAN,
          SuratPkSumber.BIDANG_USAHA,
          SuratPkSumber.STATUS_DAN_BIDANG),
      SuratPkField.PEKERJAAN),
  PENGHASILAN(
      SuratPkSumber.TOTAL_PENGHASILAN,
      List.of(SuratPkSumber.TOTAL_PENGHASILAN, SuratPkSumber.PENGHASILAN_POKOK),
      SuratPkField.PENGHASILAN),
  BPKB_NAMA(
      SuratPkSumber.ATAS_NAMA_BPKB,
      List.of(SuratPkSumber.ATAS_NAMA_BPKB, SuratPkSumber.PEMILIK_BPKB),
      SuratPkField.BPKB_NAMA),
  // Angka sewa beli hanya isi manual di versi pertama: rumus total template tidak 1:1 dengan
  // perhitungan aplikasi.
  ADMINISTRASI(ISI_MANUAL, SuratPkField.ADMINISTRASI),
  POKOK(ISI_MANUAL, SuratPkField.POKOK),
  BUNGA(ISI_MANUAL, SuratPkField.BUNGA),
  UANG_SEWA(ISI_MANUAL, SuratPkField.UANG_SEWA),
  ADM(
      ISI_MANUAL,
      List.of(SuratPkSumber.USER_PENGUNDUH, SuratPkSumber.USER_PENYIMPAN),
      SuratPkField.ADM);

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

  public static Optional<SuratPkMappingKey> dariKode(String kode) {
    return Arrays.stream(values()).filter(k -> k.name().equals(kode)).findFirst();
  }

  public String label() {
    return this == JATUH_TEMPO ? "Tanggal jatuh tempo" : fields.get(0).label();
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
