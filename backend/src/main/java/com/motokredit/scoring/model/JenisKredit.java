package com.motokredit.scoring.model;

/** Versi ini hanya Kredit Konsumsi (Modal Kerja / Investasi belum didukung). */
public enum JenisKredit {
  KONSUMSI("Konsumsi");

  private final String label;

  JenisKredit(String label) {
    this.label = label;
  }

  public String label() {
    return label;
  }
}
