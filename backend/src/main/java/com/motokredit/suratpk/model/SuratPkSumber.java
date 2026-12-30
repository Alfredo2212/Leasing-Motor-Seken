package com.motokredit.suratpk.model;

import java.util.Arrays;
import java.util.Optional;

/**
 * Katalog sumber nilai untuk field ambigu. Nama konstanta disimpan di database, jadi jangan
 * diganti.
 */
public enum SuratPkSumber {
  ISI_MANUAL("Isi manual", null),
  KONSTANTA("Konstanta teks", null),
  NAMA_CABANG("Nama cabang", "Cabang"),
  NO_REFERENSI("No. referensi kredit", "Kredit"),
  NO_KONTRAK("No. kontrak", "Kredit"),
  NO_REKENING("No. rekening kredit", "Kredit"),
  CIF("CIF", "Nasabah"),
  TANGGAL_SISTEM("Tanggal sistem", null),
  TANGGAL_MULAI("Tanggal Mulai / JT Pertama", "Kredit"),
  HP("HP", "Nasabah"),
  TELEPON_RUMAH("Telepon rumah", "Nasabah"),
  HP_LALU_TELEPON_RUMAH("HP, jika kosong telepon rumah", "Nasabah"),
  RUMUS_SALIN_KTP("Rumus salin Alamat KTP", "Nasabah"),
  DOMISILI_JIKA_BEDA("Alamat domisili jika beda", "Nasabah"),
  STATUS_PEKERJAAN("Status pekerjaan", "Nasabah"),
  BIDANG_USAHA("Bidang usaha", "Nasabah"),
  STATUS_DAN_BIDANG("Status pekerjaan + bidang usaha", "Nasabah"),
  TOTAL_PENGHASILAN("Total penghasilan", "Nasabah"),
  PENGHASILAN_POKOK("Penghasilan pokok", "Nasabah"),
  ATAS_NAMA_BPKB("Atas nama BPKB", "Agunan"),
  PEMILIK_BPKB("Pemilik BPKB", "Agunan"),
  USER_PENGUNDUH("Nama user pengunduh", null),
  USER_PENYIMPAN("Nama user penyimpan", null);

  private final String label;
  private final String asal;

  SuratPkSumber(String label, String asal) {
    this.label = label;
    this.asal = asal;
  }

  public static Optional<SuratPkSumber> dariKode(String kode) {
    return Arrays.stream(values()).filter(s -> s.name().equals(kode)).findFirst();
  }

  public String label() {
    return label;
  }

  /** Data master asal nilai ini, atau null bila bukan dari data master. */
  public String asal() {
    return asal;
  }

  /** Nilai bergantung pada siapa yang mengunduh atau menyimpan. */
  public boolean ikutUser() {
    return this == USER_PENGUNDUH || this == USER_PENYIMPAN;
  }
}
