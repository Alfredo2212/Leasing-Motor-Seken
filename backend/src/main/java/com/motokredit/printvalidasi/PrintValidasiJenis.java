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
  public static final String KAS_KASANAH = "KAS_KASANAH";
  public static final String LEDGER_LOKAL = "LEDGER_LOKAL";
  public static final String REVERSAL = "REVERSAL";
  public static final String PELUNASAN = "PELUNASAN";
  public static final String DROPPING = "DROPPING";
  public static final String INVENTARIS = "INVENTARIS";
  public static final String INVENTARIS_PENYELESAIAN = "INVENTARIS_PENYELESAIAN";
  public static final String BDD = "BDD";
  public static final String PERSEDIAAN = "PERSEDIAAN";
  public static final String PERSEDIAAN_PENGKINIAN = "PERSEDIAAN_PENGKINIAN";
  public static final String PERSEDIAAN_CONVERT = "PERSEDIAAN_CONVERT";
  public static final String PERSEDIAAN_MUTASI = "PERSEDIAAN_MUTASI";

  private PrintValidasiJenis() {}
}
