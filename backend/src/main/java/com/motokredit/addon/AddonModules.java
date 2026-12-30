package com.motokredit.addon;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Kode fitur add-on yang dikenal aplikasi. Nama fitur umum, terpisah dari nama paket. */
public final class AddonModules {

  public static final String SURAT_PK = "SURAT_PK";

  public static final List<String> ALL = List.of(SURAT_PK);

  /** Jumlah fitur terbanyak dalam satu lisensi atau paket. */
  public static final int MAKS_FITUR = 20;

  private static final Map<String, String> LABEL = Map.of(SURAT_PK, "Surat PK");
  private static final Pattern KODE = Pattern.compile("^[A-Z][A-Z0-9_]{1,31}$");

  private AddonModules() {}

  /** Bentuk yang sah untuk nama paket maupun kode fitur. */
  public static boolean kodeSah(String kode) {
    return kode != null && KODE.matcher(kode).matches();
  }

  public static boolean dikenal(String kode) {
    return kode != null && ALL.contains(kode);
  }

  public static String label(String kode) {
    return LABEL.getOrDefault(kode, kode);
  }
}
