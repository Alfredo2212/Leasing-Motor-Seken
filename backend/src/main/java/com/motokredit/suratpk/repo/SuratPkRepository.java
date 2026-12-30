package com.motokredit.suratpk.repo;

import com.motokredit.suratpk.model.SuratPkTersimpan;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Penyimpanan data Surat PK. */
public interface SuratPkRepository {

  Optional<SuratPkTersimpan> cari(long kreditId);

  /**
   * Mengganti seluruh isi dengan {@code data}.
   *
   * @param versiLama versi yang dibaca sebelumnya, 0 bila belum ada data
   * @return false bila data sudah diubah penyimpanan lain
   */
  boolean simpan(SuratPkTersimpan data, long versiLama);

  /**
   * Menghapus nilai milik nasabah lama dan menandai pergantiannya. Dijalankan di transaksi sendiri
   * supaya bisa dipanggil dari pembacaan.
   */
  void buangNilaiNasabah(long kreditId, long versiLama, long nasabahBaru, Collection<String> kode);

  /**
   * ID kredit lain milik nasabah ini yang punya isian untuk salah satu {@code kode}, terbaru
   * disimpan lebih dulu.
   */
  List<Long> cariLainMilikNasabah(long nasabahId, long kecualiKreditId, Collection<String> kode);

  void catatUnduhan(SuratPkTersimpan.Unduhan unduhan);

  /** Unduhan terbaru lebih dulu. */
  List<SuratPkTersimpan.Unduhan> riwayatUnduhan(long kreditId, int batas);
}
