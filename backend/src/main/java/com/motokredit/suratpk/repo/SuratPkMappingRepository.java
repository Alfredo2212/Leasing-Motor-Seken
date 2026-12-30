package com.motokredit.suratpk.repo;

import com.motokredit.suratpk.model.SuratPkMappingTersimpan;

/** Penyimpanan pengaturan mapping Surat PK. */
public interface SuratPkMappingRepository {

  /** @return {@link SuratPkMappingTersimpan#KOSONG} bila belum pernah disimpan */
  SuratPkMappingTersimpan baca();

  /**
   * Mengganti seluruh isi dengan {@code data}.
   *
   * @return false bila data sudah diubah penyimpanan lain
   */
  boolean simpan(SuratPkMappingTersimpan data, long versiLama);
}
