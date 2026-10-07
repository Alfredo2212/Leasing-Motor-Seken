package com.motokredit.pembukuan.amor;

/** Status baris jadwal amortisasi flat. */
public final class AmorLineStatuses {

  public static final String PENDING = "PENDING";
  public static final String POSTED = "POSTED";
  /** Inventaris penyelesaian — sisa baris jadwal dibatalkan (EOD hanya ambil PENDING). */
  public static final String CANCELLED = "CANCELLED";

  private AmorLineStatuses() {}
}
