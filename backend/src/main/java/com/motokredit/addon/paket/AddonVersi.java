package com.motokredit.addon.paket;

import java.util.regex.Pattern;

/** Perbandingan versi angka bertitik, misalnya 1.0 atau 1.0.14. */
public final class AddonVersi {

  private static final Pattern POLA = Pattern.compile("^\\d{1,6}(\\.\\d{1,6}){1,3}$");

  private AddonVersi() {}

  public static boolean sah(String versi) {
    return versi != null && POLA.matcher(versi).matches();
  }

  /** Kedua versi harus sah. Bagian yang tidak ada dianggap 0. */
  public static int banding(String a, String b) {
    String[] x = a.split("\\.");
    String[] y = b.split("\\.");
    for (int i = 0; i < Math.max(x.length, y.length); i++) {
      int c = Integer.compare(bagian(x, i), bagian(y, i));
      if (c != 0) {
        return c;
      }
    }
    return 0;
  }

  /** Versi aplikasi yang tidak berbentuk angka (misalnya "dev") tidak dibatasi. */
  public static boolean memenuhi(String terpasang, String minimum) {
    return !sah(terpasang) || banding(terpasang, minimum) >= 0;
  }

  private static int bagian(String[] v, int i) {
    return i < v.length ? Integer.parseInt(v[i]) : 0;
  }
}
