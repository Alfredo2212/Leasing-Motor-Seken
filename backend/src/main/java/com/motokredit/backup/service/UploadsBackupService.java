package com.motokredit.backup.service;

import java.io.InputStream;
import java.io.OutputStream;

/**
 * Backup / restore file unggahan (zip).
 *
 * <p>Isi zip: nasabah, agunan, avatar, company. Folder audit tidak ikut. Database tidak disentuh.
 * Backup zip: {@link UploadsBackupServiceImpl}. Restore: fase berikutnya.
 */
public interface UploadsBackupService {

  /**
   * Zip folder upload ke stream unduhan browser (manual). Tidak pernah di-auto-backup.
   *
   * <p>Nama unduhan disarankan: {@code xentrix-uploads-YYYYMMDD-HHMMSS.zip} (lihat {@code
   * BackupFilenames#uploadsZip}). Folder yang belum ada di disk boleh dilewati.
   */
  void zipTo(OutputStream out);

  /** Ganti file upload dari zip unggahan; database tidak diubah. Belum diimplementasikan. */
  void restoreFromZip(InputStream zip);
}
