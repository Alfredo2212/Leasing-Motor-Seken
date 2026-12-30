package com.motokredit.suratpk.model;

/** Kelompok field, mengikuti urutan sheet Inputan. */
public enum SuratPkBagian {
  HEADER("Header"),
  DATA_PENYEWA("DATA PENYEWA"),
  DATA_KENDARAAN("DATA KENDARAAN"),
  DATA_PENDUKUNG("DATA PENDUKUNG LAINNYA");

  private final String label;

  SuratPkBagian(String label) {
    this.label = label;
  }

  public String label() {
    return label;
  }
}
