package com.motokredit.addon.repo;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Paket add-on yang terpasang. */
public interface AddonPaketRepository {

  /**
   * Ringkasan tanpa isi berkas.
   *
   * @param hashBerkas path → SHA-256 yang dihitung dari isi tersimpan saat dibaca
   */
  record Terpasang(
      String nama,
      String versi,
      byte[] manifest,
      byte[] tandaTangan,
      Instant dipasangPada,
      String dipasangOleh,
      List<String> fitur,
      Map<String, String> hashBerkas) {}

  record Baru(
      String nama,
      String versi,
      String minXentrix,
      byte[] manifest,
      byte[] tandaTangan,
      Instant dipasangPada,
      String dipasangOleh,
      Map<String, Map<String, byte[]>> berkasPerFitur) {}

  /** Menahan pemasangan lain sampai transaksi selesai. */
  void kunci();

  List<Terpasang> semua();

  /** Isi berkas milik satu fitur di paket itu. */
  Map<String, byte[]> berkas(String paket, String fitur);

  /** Mengganti seluruh isi paket dengan nama yang sama. */
  void simpan(Baru baru);
}
