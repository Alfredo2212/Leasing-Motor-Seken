package com.motokredit.backup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class BackupFilenamesTest {

  @Test
  void sodUsesLockedPrefixAndStamp() {
    LocalDateTime at = LocalDateTime.of(2026, 11, 10, 8, 5, 9);
    assertEquals("backup-sod-20261110-080509.sql", BackupFilenames.sod(at));
  }

  @Test
  void eodUsesLockedPrefixAndStamp() {
    LocalDateTime at = LocalDateTime.of(2026, 11, 10, 17, 30, 0);
    assertEquals("backup-eod-20261110-173000.sql", BackupFilenames.eod(at));
  }

  @Test
  void detectsAutoSqlBackupFilenames() {
    assertTrue(BackupFilenames.isAutoSqlBackupFilename("backup-sod-20261110-080509.sql"));
    assertTrue(BackupFilenames.isAutoSqlBackupFilename("backup-eod-20261110-173000.sql"));
    assertFalse(BackupFilenames.isAutoSqlBackupFilename("manual-download.sql"));
    assertFalse(BackupFilenames.isAutoSqlBackupFilename("backup-sod-20261110-080509.zip"));
    assertFalse(BackupFilenames.isAutoSqlBackupFilename(null));
    assertFalse(BackupFilenames.isAutoSqlBackupFilename("  "));
  }

  @Test
  void manualDatabaseSqlUsesLockedPrefixAndStamp() {
    LocalDateTime at = LocalDateTime.of(2026, 11, 10, 9, 1, 2);
    assertEquals("xentrix-database-20261110-090102.sql", BackupFilenames.manualDatabaseSql(at));
  }

  @Test
  void uploadsZipUsesLockedPrefixAndStamp() {
    LocalDateTime at = LocalDateTime.of(2026, 11, 10, 14, 7, 3);
    assertEquals("xentrix-uploads-20261110-140703.zip", BackupFilenames.uploadsZip(at));
  }

  @Test
  void restoreConfirmTokenIsExactRestore() {
    assertEquals("RESTORE", BackupConstants.RESTORE_CONFIRM_TOKEN);
    assertEquals(100, BackupConstants.AUTO_RETENTION_MAX);
  }
}
