package com.motokredit.backup.service;

import java.io.InputStream;
import java.io.OutputStream;

/**
 * Backup / restore file unggahan (zip).
 *
 * <p>Isi zip: nasabah, agunan, avatar, company. Folder audit tidak ikut. Database tidak disentuh.
 */
public interface UploadsBackupService {

  /**
   * Zip folder upload ke stream unduhan browser (manual). Tidak pernah di-auto-backup.
   *
   * <p>Nama unduhan disarankan: {@code xentrix-uploads-YYYYMMDD-HHMMSS.zip} (lihat {@code
   * BackupFilenames#uploadsZip}). Folder yang belum ada di disk boleh dilewati.
   */
  void zipTo(OutputStream out);

  /**
   * Ganti isi empat root upload dari zip unggahan; database tidak diubah.
   *
   * <p>Wajib {@code confirmToken} persis {@code RESTORE}. Nama file harus berakhiran {@code .zip}.
   * Isi zip di-unpack ke temp, divalidasi, lalu diganti secara atomik per root (nasabah, agunan,
   * avatar, company). Folder di luar keempat root (mis. audit) tidak disentuh.
   *
   * @param zip isi arsip
   * @param originalFilename nama file asli (validasi ekstensi {@code .zip})
   * @param confirmToken harus sama dengan token konfirmasi restore
   */
  void restoreFromZip(InputStream zip, String originalFilename, String confirmToken);
}
