package com.motokredit.printvalidasi;

/**
 * Jenis resolver header cetak. Fase berikutnya menambah konstanta + cabang di {@link
 * PrintValidasiService#resolvePosted(String, Long)}.
 */
public final class PrintValidasiJenis {

  public static final String SETORAN = "SETORAN";
  public static final String PENARIKAN = "PENARIKAN";
  public static final String PEMINDAHBUKUAN = "PEMINDAHBUKUAN";
  public static final String PENDAPATAN = "PENDAPATAN";
  public static final String BIAYA = "BIAYA";

  private PrintValidasiJenis() {}
}
