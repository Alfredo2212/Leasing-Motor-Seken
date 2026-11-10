package com.motokredit.backup.service.stub;

import com.motokredit.backup.service.DatabaseBackupService;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Path;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Stub Phase 1 — belum menjalankan pg_dump / psql.
 *
 * @see DatabaseBackupService
 */
@Service
public class DatabaseBackupServiceStub implements DatabaseBackupService {

  @Override
  public void dumpTo(OutputStream out) {
    throw NotImplementedBackupSupport.notImplemented("dump database manual", "fase dump/restore");
  }

  @Override
  public void restoreFrom(InputStream sql) {
    throw NotImplementedBackupSupport.notImplemented(
        "restore database dari unggahan", "fase dump/restore");
  }

  @Override
  public void dumpToFile(Path targetFile) {
    throw NotImplementedBackupSupport.notImplemented(
        "dump database ke file server", "fase dump/restore + auto-backup");
  }

  @Override
  public List<AutoBackupEntry> listAutoBackups() {
    throw NotImplementedBackupSupport.notImplemented(
        "daftar auto-backup", "fase daftar + unduh auto-backup");
  }
}
