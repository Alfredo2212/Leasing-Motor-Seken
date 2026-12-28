package com.motokredit.scoring.model;

public enum JenisPemohon {
  PERORANGAN("Perorangan"),
  BADAN_USAHA("Badan Usaha");

  private final String label;

  JenisPemohon(String label) {
    this.label = label;
  }

  public String label() {
    return label;
  }
}
