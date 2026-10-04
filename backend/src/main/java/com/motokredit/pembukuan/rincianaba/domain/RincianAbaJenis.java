package com.motokredit.pembukuan.rincianaba.domain;

/**
 * Jenis Rincian ABA.
 * Tabungan & Giro aktif (demand deposit, shared by Tabungan & Giro);
 * Deposito terpisah (multi-placement).
 */
public final class RincianAbaJenis {

  public static final String TABUNGAN = "TABUNGAN";
  public static final String GIRO = "GIRO";
  public static final String DEPOSITO = "DEPOSITO";

  private RincianAbaJenis() {}
}
