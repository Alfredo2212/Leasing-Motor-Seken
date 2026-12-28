package com.motokredit.scoring.model;

/** Pita hasil Rekap 5C, urut dari terendah. */
public enum KategoriKelayakan {
  TIDAK_LAYAK("Tidak layak"),
  KURANG_LAYAK("Kurang layak"),
  CUKUP_LAYAK("Cukup layak"),
  LAYAK("Layak"),
  SANGAT_LAYAK("Sangat layak");

  private final String label;

  KategoriKelayakan(String label) {
    this.label = label;
  }

  public String label() {
    return label;
  }
}
