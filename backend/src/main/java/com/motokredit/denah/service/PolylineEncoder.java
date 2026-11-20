package com.motokredit.denah.service;

/** Encoded polyline dua titik (garis lurus A ke B) untuk fallback Routes. */
public final class PolylineEncoder {

  private PolylineEncoder() {}

  public static String encode(double lat1, double lng1, double lat2, double lng2) {
    StringBuilder out = new StringBuilder();
    int lat = scale(lat1);
    int lng = scale(lng1);
    write(out, lat);
    write(out, lng);
    write(out, scale(lat2) - lat);
    write(out, scale(lng2) - lng);
    return out.toString();
  }

  private static int scale(double value) {
    return (int) Math.round(value * 1e5);
  }

  private static void write(StringBuilder out, int value) {
    int signed = value << 1;
    if (value < 0) {
      signed = ~signed;
    }
    while (signed >= 0x20) {
      out.append((char) ((0x20 | (signed & 0x1f)) + 63));
      signed >>= 5;
    }
    out.append((char) (signed + 63));
  }
}
