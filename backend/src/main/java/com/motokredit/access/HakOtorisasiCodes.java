package com.motokredit.access;

import java.util.List;
import java.util.Set;

/** Jenis HAK OTORISASI MVP (blueprint §0 / §5.2) — terpisah dari menu. */
public final class HakOtorisasiCodes {

  public static final String DROPPING_KREDIT = "DROPPING_KREDIT";
  public static final String OTOR_TRANSAKSI = "OTOR_TRANSAKSI";
  public static final String OTOR_REVERSAL = "OTOR_REVERSAL";
  public static final String OTOR_PELUNASAN_DIPERCEPAT = "OTOR_PELUNASAN_DIPERCEPAT";
  public static final String PENGKINIAN_DATA = "PENGKINIAN_DATA";
  /** Pengkinian Persediaan + convert Kendaraan → Agunan. */
  public static final String OTOR_PERSEDIAAN = "OTOR_PERSEDIAAN";

  public static final List<String> ALL = List.of(
      DROPPING_KREDIT,
      OTOR_TRANSAKSI,
      OTOR_REVERSAL,
      OTOR_PELUNASAN_DIPERCEPAT,
      PENGKINIAN_DATA,
      OTOR_PERSEDIAAN);

  public static final Set<String> ALL_SET = Set.copyOf(ALL);

  private HakOtorisasiCodes() {
  }

  public static boolean isValid(String jenis) {
    return jenis != null && ALL_SET.contains(jenis);
  }

  /** Label UI (Bahasa Indonesia); kode penyimpanan tetap OTOR_*. */
  public static String labelOf(String jenis) {
    if (jenis == null) {
      return "";
    }
    return switch (jenis) {
      case OTOR_TRANSAKSI -> "Otorisasi Transaksi";
      case OTOR_REVERSAL -> "Otorisasi Reversal";
      case OTOR_PELUNASAN_DIPERCEPAT -> "Otorisasi Pelunasan Dipercepat";
      case DROPPING_KREDIT -> "Otorisasi Dropping Kredit";
      case PENGKINIAN_DATA -> "Pengkinian Data";
      case OTOR_PERSEDIAAN -> "Otorisasi Persediaan";
      default -> jenis;
    };
  }
}
