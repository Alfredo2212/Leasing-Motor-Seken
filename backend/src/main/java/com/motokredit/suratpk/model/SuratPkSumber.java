package com.motokredit.suratpk.model;

/** Katalog sumber nilai untuk field ambigu. */
public enum SuratPkSumber {
  ISI_MANUAL("Isi manual"),
  KONSTANTA("Konstanta teks"),
  NO_REFERENSI("No. referensi kredit"),
  TANGGAL_SISTEM("Tanggal sistem"),
  TANGGAL_MULAI("Tanggal Mulai / JT Pertama"),
  HP_LALU_TELEPON_RUMAH("HP, jika kosong telepon rumah"),
  RUMUS_SALIN_KTP("Rumus salin Alamat KTP"),
  STATUS_PEKERJAAN("Status pekerjaan"),
  TOTAL_PENGHASILAN("Total penghasilan"),
  ATAS_NAMA_BPKB("Atas nama BPKB");

  private final String label;

  SuratPkSumber(String label) {
    this.label = label;
  }

  public String label() {
    return label;
  }
}
