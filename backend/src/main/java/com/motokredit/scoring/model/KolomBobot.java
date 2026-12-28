package com.motokredit.scoring.model;

/** Kolom bobot indikator. TUNGGAL dipakai aspek yang bobotnya tidak bergantung jenis pemohon. */
public enum KolomBobot {
  TUNGGAL("Bobot"),
  PERORANGAN("Perorangan"),
  BADAN_USAHA("Badan Usaha"),
  PENGUSAHA("Pengusaha"),
  NON_PENGUSAHA("Non Pengusaha");

  private final String label;

  KolomBobot(String label) {
    this.label = label;
  }

  public String label() {
    return label;
  }

  public static KolomBobot of(JenisPemohon jenisPemohon) {
    if (jenisPemohon == null) {
      return null;
    }
    return jenisPemohon == JenisPemohon.PERORANGAN ? PERORANGAN : BADAN_USAHA;
  }

  public static KolomBobot of(Pekerjaan pekerjaan) {
    if (pekerjaan == null) {
      return null;
    }
    return pekerjaan == Pekerjaan.PENGUSAHA ? PENGUSAHA : NON_PENGUSAHA;
  }
}
