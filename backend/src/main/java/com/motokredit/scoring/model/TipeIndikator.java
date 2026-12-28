package com.motokredit.scoring.model;

/** Cara skala indikator ditentukan: MANUAL diisi analis, sisanya dihitung otomatis. */
public enum TipeIndikator {
  MANUAL,
  PERTUMBUHAN_ASET,
  NPM,
  ISCR,
  DSCR,
  JENIS_AGUNAN,
  RASIO_AGUNAN;

  public boolean isOtomatis() {
    return this != MANUAL;
  }
}
