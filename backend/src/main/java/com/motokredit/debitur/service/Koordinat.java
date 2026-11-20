package com.motokredit.debitur.service;

import com.motokredit.common.web.ApiException;
import java.util.Objects;
import org.springframework.http.HttpStatus;

/** Lat/lng desimal. Pasangan 0,0 dianggap kosong dan menjadi null. */
public final class Koordinat {

  public record Pair(Double lat, Double lng) {}

  private Koordinat() {}

  public static Pair normalize(Double lat, Double lng) {
    if (lat == null && lng == null) {
      return new Pair(null, null);
    }
    if (lat == null || lng == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Latitude dan longitude harus diisi berpasangan.");
    }
    if (lat == 0d && lng == 0d) {
      return new Pair(null, null);
    }
    if (lat < -90d || lat > 90d) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Latitude tidak valid.");
    }
    if (lng < -180d || lng > 180d) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Longitude tidak valid.");
    }
    return new Pair(lat, lng);
  }

  public static boolean changed(Double latLama, Double lngLama, Double latBaru, Double lngBaru) {
    return !Objects.equals(latLama, latBaru) || !Objects.equals(lngLama, lngBaru);
  }

  public static String teks(Double value) {
    return value == null ? "" : Double.toString(value);
  }

  public static Double parse(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    try {
      return Double.valueOf(raw.trim());
    } catch (NumberFormatException ex) {
      throw new ApiException(HttpStatus.CONFLICT, "Nilai koordinat pada snapshot pengkinian tidak valid.");
    }
  }
}
