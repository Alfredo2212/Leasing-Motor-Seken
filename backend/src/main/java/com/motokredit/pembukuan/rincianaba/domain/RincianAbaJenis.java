package com.motokredit.pembukuan.rincianaba.domain;

/** Jenis Rincian ABA — v1 hanya {@link #TABUNGAN}. */
public final class RincianAbaJenis {

  public static final String TABUNGAN = "TABUNGAN";
  public static final String GIRO = "GIRO";
  public static final String DEPOSITO = "DEPOSITO";

  private RincianAbaJenis() {}
}
