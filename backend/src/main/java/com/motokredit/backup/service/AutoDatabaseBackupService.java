package com.motokredit.backup.service;

import java.nio.file.Path;
import java.time.LocalDateTime;

/**
 * Auto SQL backup di server sebelum Start of Day / End of Day.
 *
 * <p>Hanya berjalan jika {@link BackupFeatureGate#isBackupFeatureAllowed()}. Kegagalan harus
 * memblokir SOD/EOD (hook fase berikutnya). Uploads tidak pernah di-auto-backup. Retensi: maks
 * file terbaru sesuai {@code app.backup.retention-max}.
 *
 * <p>Implementasi nyata + hook EOD/SOD: fase berikutnya. Phase 1 hanya kerangka.
 */
public interface AutoDatabaseBackupService {

  /**
   * Buat backup sebelum Start of Day.
   *
   * @return path file yang ditulis, atau empty/null-equivalent bila fitur tidak diizinkan (skip)
   */
  Path backupBeforeStartOfDay(LocalDateTime at);

  /**
   * Buat backup sebelum End of Day (termasuk tiap hari cascade libur).
   *
   * @return path file yang ditulis, atau empty/null-equivalent bila fitur tidak diizinkan (skip)
   */
  Path backupBeforeEndOfDay(LocalDateTime at);

  /** Hapus file auto terlama hingga jumlah file ≤ retensi. Download manual tidak dihitung. */
  void enforceRetention();
}
