package com.motokredit.backup;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Pembentuk nama file backup.
 *
 * <p>Auto SQL: {@code backup-sod-YYYYMMDD-HHMMSS.sql} / {@code backup-eod-YYYYMMDD-HHMMSS.sql}.
 * Uploads manual: {@code xentrix-uploads-YYYYMMDD-HHMMSS.zip}.
 */
public final class BackupFilenames {

  private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

  private BackupFilenames() {}

  /** Nama file auto-backup sebelum Start of Day. */
  public static String sod(LocalDateTime at) {
    return BackupConstants.AUTO_SOD_PREFIX + stamp(at) + BackupConstants.SQL_EXTENSION;
  }

  /** Nama file auto-backup sebelum End of Day. */
  public static String eod(LocalDateTime at) {
    return BackupConstants.AUTO_EOD_PREFIX + stamp(at) + BackupConstants.SQL_EXTENSION;
  }

  /** Nama file unduhan backup database (sql) manual. */
  public static String manualDatabaseSql(LocalDateTime at) {
    return BackupConstants.DATABASE_SQL_PREFIX + stamp(at) + BackupConstants.SQL_EXTENSION;
  }

  /** Nama file unduhan backup uploads (zip) manual. */
  public static String uploadsZip(LocalDateTime at) {
    return BackupConstants.UPLOADS_ZIP_PREFIX + stamp(at) + BackupConstants.ZIP_EXTENSION;
  }

  /** True jika nama file memakai prefiks auto SOD/EOD dan berakhiran {@code .sql}. */
  public static boolean isAutoSqlBackupFilename(String filename) {
    if (filename == null || filename.isBlank()) {
      return false;
    }
    String name = filename.trim();
    if (!name.endsWith(BackupConstants.SQL_EXTENSION)) {
      return false;
    }
    return name.startsWith(BackupConstants.AUTO_SOD_PREFIX)
        || name.startsWith(BackupConstants.AUTO_EOD_PREFIX);
  }

  private static String stamp(LocalDateTime at) {
    return Objects.requireNonNull(at, "at").format(STAMP);
  }
}
