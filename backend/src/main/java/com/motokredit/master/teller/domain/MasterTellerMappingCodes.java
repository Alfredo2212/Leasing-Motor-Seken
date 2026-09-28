package com.motokredit.master.teller.domain;

import java.util.List;

/** Blueprint §12.14 B — baris mapping fix Master Teller. */
public final class MasterTellerMappingCodes {

  public static final String SETORAN_TUNAI = "SETORAN_TUNAI";
  public static final String SETORAN_TRANSFER = "SETORAN_TRANSFER";
  public static final String PELUNASAN_POKOK = "PELUNASAN_POKOK";
  public static final String PELUNASAN_BUNGA = "PELUNASAN_BUNGA";
  public static final String PELUNASAN_PENALTY = "PELUNASAN_PENALTY";
  public static final String PELUNASAN_DENDA = "PELUNASAN_DENDA";

  public static final List<String> ALL =
      List.of(
          SETORAN_TUNAI,
          SETORAN_TRANSFER,
          PELUNASAN_POKOK,
          PELUNASAN_BUNGA,
          PELUNASAN_PENALTY,
          PELUNASAN_DENDA);

  private MasterTellerMappingCodes() {}

  public static String forSetoranMetode(String metode) {
    if ("TUNAI".equals(metode)) {
      return SETORAN_TUNAI;
    }
    if ("TRANSFER".equals(metode)) {
      return SETORAN_TRANSFER;
    }
    throw new IllegalArgumentException("Metode setoran tidak valid: " + metode);
  }

  public static String labelOf(String code) {
    return switch (code) {
      case SETORAN_TUNAI -> "Setoran Tunai";
      case SETORAN_TRANSFER -> "Setoran Transfer";
      case PELUNASAN_POKOK -> "Pelunasan — Pokok";
      case PELUNASAN_BUNGA -> "Pelunasan — Bunga";
      case PELUNASAN_PENALTY -> "Pelunasan — Penalty";
      case PELUNASAN_DENDA -> "Pelunasan — Denda";
      default -> code;
    };
  }
}
