package com.xentrix.hq.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Fitur add-on yang bisa dilisensikan. Harus selaras dengan {@code AddonModules} di CORE. */
public final class HqAddonCatalog {

  public record Fitur(String kode, String label) {}

  public static final List<Fitur> FITUR = List.of(new Fitur("SURAT_PK", "Surat PK"));

  private static final Pattern KODE = Pattern.compile("^[A-Z][A-Z0-9_]{1,31}$");

  private HqAddonCatalog() {}

  public static boolean kodeSah(String kode) {
    return kode != null && KODE.matcher(kode).matches();
  }

  public static String normalizePaket(String raw) {
    String paket = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
    if (paket.isEmpty()) {
      throw bad("Nama paket add-on wajib diisi.");
    }
    if (!kodeSah(paket)) {
      throw bad(
          "Nama paket add-on harus 2–32 karakter, diawali huruf, dan hanya berisi huruf, angka, atau garis bawah.");
    }
    return paket;
  }

  public static List<String> normalizeFitur(List<String> raw) {
    if (raw == null || raw.isEmpty()) {
      throw bad("Pilih minimal satu fitur add-on.");
    }
    List<String> hasil = new ArrayList<>();
    for (String f : raw) {
      String kode = f == null ? "" : f.trim().toUpperCase(Locale.ROOT);
      if (FITUR.stream().noneMatch(k -> k.kode().equals(kode))) {
        throw bad("Fitur add-on tidak dikenal.");
      }
      if (!hasil.contains(kode)) {
        hasil.add(kode);
      }
    }
    return List.copyOf(hasil);
  }

  private static ResponseStatusException bad(String pesan) {
    return new ResponseStatusException(HttpStatus.BAD_REQUEST, pesan);
  }
}
