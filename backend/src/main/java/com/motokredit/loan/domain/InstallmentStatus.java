package com.motokredit.loan.domain;

/** Status baris jadwal angsuran — blueprint §12.7. */
public final class InstallmentStatus {

  public static final String BEFOREDUE = "BEFOREDUE";
  public static final String DUE = "DUE";
  public static final String OVERDUE = "OVERDUE";
  public static final String PARTIAL = "PARTIAL";
  public static final String PAID = "PAID";

  private InstallmentStatus() {}
}
