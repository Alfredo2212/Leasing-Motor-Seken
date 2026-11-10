package com.motokredit.backup.service;

import java.nio.file.Path;
import java.time.LocalDateTime;

/**
 * Auto SQL backup di server sebelum Start of Day / End of Day.
 *
 * <p>Hanya berjalan jika {@link BackupFeatureGate#isBackupFeatureAllowed()}. Kegagalan memblokir
 * SOD/EOD. Uploads tidak pernah di-auto-backup. Retensi: maks file terbaru sesuai {@code
 * app.backup.retention-max}.
 */
public interface AutoDatabaseBackupService {

  /**
   * Buat backup sebelum Start of Day.
   *
   * @return path file yang ditulis, atau {@code null} bila fitur tidak diizinkan (skip)
   */
  Path backupBeforeStartOfDay(LocalDateTime at);

  /**
   * Buat backup sebelum End of Day (termasuk tiap hari cascade libur).
   *
   * @return path file yang ditulis, atau {@code null} bila fitur tidak diizinkan (skip)
   */
  Path backupBeforeEndOfDay(LocalDateTime at);

  /** Hapus file auto terlama hingga jumlah file ≤ retensi. Download manual tidak dihitung. */
  void enforceRetention();
}
