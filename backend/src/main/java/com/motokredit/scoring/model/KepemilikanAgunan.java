package com.motokredit.scoring.model;

public enum KepemilikanAgunan {
  MILIK_PEMOHON("Milik Pemohon"),
  MILIK_PIHAK_LAIN("Milik Pihak Lain");

  private final String label;

  KepemilikanAgunan(String label) {
    this.label = label;
  }

  public String label() {
    return label;
  }
}
