package com.motokredit.suratpk.model;

import java.time.Instant;
import java.util.List;

/** Data Surat PK yang tersimpan untuk satu kredit. */
public record SuratPkTersimpan(
    long kreditId,
    long nasabahId,
    Long agunanId,
    boolean nasabahDiganti,
    long versi,
    Long penyimpanId,
    Instant disimpanPada,
    List<Nilai> nilai) {

  /**
   * @param agunanId agunan pemilik nilai kendaraan, null bila menempel ke kredit
   * @param nilai bentuk teks baku, null bila sengaja dikosongkan
   * @param nilaiAsli nilai asli saat nilai ini disimpan
   */
  public record Nilai(Long agunanId, String kode, String nilai, String nilaiAsli) {}

  public record Unduhan(long kreditId, Long userId, Instant pada) {}
}
