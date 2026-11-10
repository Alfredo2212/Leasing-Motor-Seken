package com.motokredit.backup.service;

import java.io.InputStream;
import java.io.OutputStream;

/**
 * Backup / restore file unggahan (zip).
 *
 * <p>Isi zip: nasabah, agunan, avatar, company. Folder audit tidak ikut. Database tidak disentuh.
 * Implementasi nyata: fase berikutnya. Phase 1 hanya kerangka.
 */
public interface UploadsBackupService {

  /** Zip folder upload ke stream unduhan browser (manual). Tidak pernah di-auto-backup. */
  void zipTo(OutputStream out);

  /** Ganti file upload dari zip unggahan; database tidak diubah. */
  void restoreFromZip(InputStream zip);
}
