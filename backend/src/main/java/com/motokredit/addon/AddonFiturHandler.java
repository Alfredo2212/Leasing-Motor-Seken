package com.motokredit.addon;

import java.util.Map;
import java.util.Set;

/** Dipasang oleh tiap modul add-on untuk menyatakan dan memeriksa isi paketnya. */
public interface AddonFiturHandler {

  String kode();

  /** Path berkas yang wajib ada di paket. Berkas lain tidak diterima. */
  Set<String> berkas();

  /**
   * Memeriksa isi berkas.
   *
   * @throws com.motokredit.common.web.ApiException bila isi tidak sesuai
   */
  void periksa(Map<String, byte[]> isi);
}
