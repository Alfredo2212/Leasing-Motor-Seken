package com.motokredit.suratpk.model;

import java.util.EnumMap;
import java.util.Map;

/** Pilihan sumber untuk setiap baris mapping. Baris yang tidak diatur memakai sumber bawaan. */
public final class SuratPkMapping {

  /** @param konstanta hanya dipakai bila {@code sumber} adalah KONSTANTA */
  public record Pilihan(SuratPkSumber sumber, String konstanta) {}

  private final Map<SuratPkMappingKey, Pilihan> pilihan = new EnumMap<>(SuratPkMappingKey.class);

  public SuratPkMapping(Map<SuratPkMappingKey, Pilihan> diatur) {
    for (SuratPkMappingKey key : SuratPkMappingKey.values()) {
      Pilihan p = diatur.get(key);
      if (p == null) {
        p = new Pilihan(key.bawaan(), null);
      } else if (!key.pilihan().contains(p.sumber())) {
        throw new IllegalArgumentException(
            "Sumber " + p.sumber() + " tidak tersedia untuk " + key + ".");
      }
      pilihan.put(key, p);
    }
  }

  public static SuratPkMapping bawaan() {
    return new SuratPkMapping(Map.of());
  }

  /** Mapping baru: baris di {@code atas} menimpa baris mapping ini. */
  public SuratPkMapping dengan(Map<SuratPkMappingKey, Pilihan> atas) {
    Map<SuratPkMappingKey, Pilihan> gabung = new EnumMap<>(pilihan);
    gabung.putAll(atas);
    return new SuratPkMapping(gabung);
  }

  public Pilihan untuk(SuratPkMappingKey key) {
    return pilihan.get(key);
  }
}
