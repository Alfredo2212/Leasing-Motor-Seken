package com.motokredit.access;

import java.util.List;
import java.util.Set;

/** Jenis HAK OTORISASI MVP (blueprint §0 / §5.2) — terpisah dari menu. */
public final class HakOtorisasiCodes {

  public static final String DROPPING_KREDIT = "DROPPING_KREDIT";
  public static final String OTOR_TELLER = "OTOR_TELLER";
  public static final String OTOR_REVERSAL = "OTOR_REVERSAL";
  public static final String OTOR_PELUNASAN_DIPERCEPAT = "OTOR_PELUNASAN_DIPERCEPAT";

  public static final List<String> ALL = List.of(
      DROPPING_KREDIT,
      OTOR_TELLER,
      OTOR_REVERSAL,
      OTOR_PELUNASAN_DIPERCEPAT);

  public static final Set<String> ALL_SET = Set.copyOf(ALL);

  private HakOtorisasiCodes() {
  }

  public static boolean isValid(String jenis) {
    return jenis != null && ALL_SET.contains(jenis);
  }
}
