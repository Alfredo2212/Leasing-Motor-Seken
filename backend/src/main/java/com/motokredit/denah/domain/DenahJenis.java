package com.motokredit.denah.domain;

public enum DenahJenis {
  DOMISILI,
  TEMPAT_TINGGAL,
  TEMPAT_KERJA,
  TAMBAHAN;

  public String labelTetap() {
    return switch (this) {
      case DOMISILI -> "DOMISILI";
      case TEMPAT_TINGGAL -> "TEMPAT TINGGAL";
      case TEMPAT_KERJA -> "TEMPAT KERJA";
      case TAMBAHAN -> "TAMBAHAN";
    };
  }

  public boolean slotTetap() {
    return this != TAMBAHAN;
  }
}
