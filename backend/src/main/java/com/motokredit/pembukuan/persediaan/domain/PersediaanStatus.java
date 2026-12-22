package com.motokredit.pembukuan.persediaan.domain;

public final class PersediaanStatus {
  public static final String AKTIF = "AKTIF";
  public static final String DIPINDAHKAN_AGUNAN = "DIPINDAHKAN_AGUNAN";
  public static final String TERJUAL = "TERJUAL";
  /** Pengadaan di-reverse. Bukan stok aktif. */
  public static final String REVERSED = "REVERSED";

  private PersediaanStatus() {}
}
