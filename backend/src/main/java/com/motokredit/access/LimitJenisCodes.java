package com.motokredit.access;

/** Kunci limit untuk filter kandidat OTOR_TRANSAKSI / cek overlimit. */
public final class LimitJenisCodes {

  public static final String SETORAN = "SETORAN";
  public static final String PENARIKAN = "PENARIKAN";
  public static final String PEMINDAHBUKUAN = "PEMINDAHBUKUAN";
  public static final String PENDAPATAN = "PENDAPATAN";
  public static final String BIAYA = "BIAYA";
  public static final String KAS_KASANAH = "KAS_KASANAH";
  public static final String LEDGER = "LEDGER";
  public static final String REVERSAL = "REVERSAL";
  public static final String INVENTARIS = "INVENTARIS";
  public static final String BDD = "BDD";
  /** Dibaca untuk posting Lainnya. Bukan limitJenis OTOR_TRANSAKSI. */
  public static final String PERSEDIAAN = "PERSEDIAAN";

  private LimitJenisCodes() {}

  public static boolean isValid(String code) {
    return SETORAN.equals(code)
        || PENARIKAN.equals(code)
        || PEMINDAHBUKUAN.equals(code)
        || PENDAPATAN.equals(code)
        || BIAYA.equals(code)
        || KAS_KASANAH.equals(code)
        || LEDGER.equals(code)
        || REVERSAL.equals(code)
        || INVENTARIS.equals(code)
        || BDD.equals(code);
  }
}
