package com.motokredit.loan.domain;

public final class LoanContractStatus {

  public static final String DRAFT_INPUT = "DRAFT_INPUT";
  public static final String MENUNGGU_OTORISASI_DROPPING = "MENUNGGU_OTORISASI_DROPPING";
  public static final String ACTIVE = "ACTIVE";
  public static final String DITOLAK = "DITOLAK";
  public static final String PAID_OFF = "PAID_OFF";
  /** Dropping/aktivasi di-reverse. Bukan ACTIVE; nomor kontrak/rekening tetap menempel. */
  public static final String REVERSED = "REVERSED";

  private LoanContractStatus() {}
}
