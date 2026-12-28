package com.motokredit.scoring.domain;

public final class ScoringStatus {

  /** Bisa diubah dan dihapus. */
  public static final String DRAFT = "DRAFT";
  /** Terkunci; laporan bisa dicetak. */
  public static final String FINAL = "FINAL";

  private ScoringStatus() {}
}
