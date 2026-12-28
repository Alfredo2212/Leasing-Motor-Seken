package com.motokredit.scoring.model;

public enum Pekerjaan {
  PENGUSAHA("Pengusaha"),
  NON_PENGUSAHA("Non Pengusaha");

  private final String label;

  Pekerjaan(String label) {
    this.label = label;
  }

  public String label() {
    return label;
  }
}
