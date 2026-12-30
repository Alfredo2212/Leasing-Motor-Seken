package com.motokredit.suratpk.model;

import java.time.Instant;
import java.util.List;

/**
 * Pengaturan mapping yang disimpan di Master Kredit. Hanya baris yang berbeda dari default paket.
 *
 * @param versi 0 bila belum pernah disimpan
 */
public record SuratPkMappingTersimpan(
    long versi, Long penyimpanId, Instant disimpanPada, List<Baris> baris) {

  public static final SuratPkMappingTersimpan KOSONG =
      new SuratPkMappingTersimpan(0, null, null, List.of());

  public record Baris(String kode, String sumber, String konstanta) {}
}
