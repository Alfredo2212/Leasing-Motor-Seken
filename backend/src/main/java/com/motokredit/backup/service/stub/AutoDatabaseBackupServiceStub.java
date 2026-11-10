package com.motokredit.backup.service.stub;

import com.motokredit.backup.service.AutoDatabaseBackupService;
import java.nio.file.Path;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;

/**
 * Stub Phase 1 — belum menulis auto SQL backup / retensi / hook SOD/EOD.
 *
 * @see AutoDatabaseBackupService
 */
@Service
public class AutoDatabaseBackupServiceStub implements AutoDatabaseBackupService {

  @Override
  public Path backupBeforeStartOfDay(LocalDateTime at) {
    throw NotImplementedBackupSupport.notImplemented(
        "auto-backup sebelum Start of Day", "fase auto-backup + hook SOD");
  }

  @Override
  public Path backupBeforeEndOfDay(LocalDateTime at) {
    throw NotImplementedBackupSupport.notImplemented(
        "auto-backup sebelum End of Day", "fase auto-backup + hook EOD");
  }

  @Override
  public void enforceRetention() {
    throw NotImplementedBackupSupport.notImplemented(
        "retensi auto-backup", "fase auto-backup");
  }
}
