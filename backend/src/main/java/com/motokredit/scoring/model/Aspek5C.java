package com.motokredit.scoring.model;

import java.util.List;
import java.util.Set;

/** Urutan enum = urutan baris Rekap 5C. */
public enum Aspek5C {
  CHARACTER(
      "Character",
      List.of(KolomBobot.TUNGGAL),
      Set.of(TipeIndikator.MANUAL)),
  CAPACITY(
      "Capacity",
      List.of(KolomBobot.PERORANGAN, KolomBobot.BADAN_USAHA),
      Set.of(
          TipeIndikator.MANUAL,
          TipeIndikator.PERTUMBUHAN_ASET,
          TipeIndikator.NPM,
          TipeIndikator.ISCR,
          TipeIndikator.DSCR)),
  CAPITAL(
      "Capital",
      List.of(KolomBobot.PENGUSAHA, KolomBobot.NON_PENGUSAHA),
      Set.of(TipeIndikator.MANUAL)),
  CONDITION(
      "Condition",
      List.of(KolomBobot.PENGUSAHA, KolomBobot.NON_PENGUSAHA),
      Set.of(TipeIndikator.MANUAL)),
  COLLATERAL(
      "Collateral",
      List.of(KolomBobot.TUNGGAL),
      Set.of(TipeIndikator.MANUAL, TipeIndikator.JENIS_AGUNAN, TipeIndikator.RASIO_AGUNAN));

  public static final int MAKS_INDIKATOR = 10;

  private final String label;
  private final List<KolomBobot> kolomBobot;
  private final Set<TipeIndikator> tipeDiizinkan;

  Aspek5C(String label, List<KolomBobot> kolomBobot, Set<TipeIndikator> tipeDiizinkan) {
    this.label = label;
    this.kolomBobot = kolomBobot;
    this.tipeDiizinkan = tipeDiizinkan;
  }

  public String label() {
    return label;
  }

  public List<KolomBobot> kolomBobot() {
    return kolomBobot;
  }

  public Set<TipeIndikator> tipeDiizinkan() {
    return tipeDiizinkan;
  }

  /** Kolom bobot yang dipakai untuk pemohon ini; null bila pilihan pemohon belum diisi. */
  public KolomBobot kolomUntuk(Pekerjaan pekerjaan, JenisPemohon jenisPemohon) {
    return switch (this) {
      case CHARACTER, COLLATERAL -> KolomBobot.TUNGGAL;
      case CAPACITY -> KolomBobot.of(jenisPemohon);
      case CAPITAL, CONDITION -> KolomBobot.of(pekerjaan);
    };
  }
}
