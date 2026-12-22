package com.motokredit.pembukuan.amor;

/** Status header transaksi Inventaris / BDD. */
public final class TransaksiAmorStatuses {

  public static final String MENUNGGU_OTOR = "MENUNGGU_OTOR";
  public static final String AKTIF = "AKTIF";
  public static final String DITOLAK = "DITOLAK";
  /** Inventaris only — setelah penyelesaian (bukan BDD). */
  public static final String SELESAI = "SELESAI";
  /** Pengadaan di-reverse. Header tidak lagi hidup. */
  public static final String REVERSED = "REVERSED";

  private TransaksiAmorStatuses() {}
}
