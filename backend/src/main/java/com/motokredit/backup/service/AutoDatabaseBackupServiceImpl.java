package com.motokredit.backup.service;

import com.motokredit.backup.BackupFilenames;
import com.motokredit.backup.config.BackupProperties;
import com.motokredit.common.web.ApiException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Auto SQL backup sebelum SOD/EOD. Hanya berjalan saat lisensi {@code UNLOCKED}; selain itu no-op
 * sukses (skip). Kegagalan dump memblokir SOD/EOD dengan pesan Indonesia yang actionable. Uploads
 * tidak pernah di-auto-backup.
 */
@Service
public class AutoDatabaseBackupServiceImpl implements AutoDatabaseBackupService {

  private static final Logger log = LoggerFactory.getLogger(AutoDatabaseBackupServiceImpl.class);

  private final BackupFeatureGate featureGate;
  private final DatabaseBackupService databaseBackupService;
  private final BackupProperties backupProperties;

  public AutoDatabaseBackupServiceImpl(
      BackupFeatureGate featureGate,
      DatabaseBackupService databaseBackupService,
      BackupProperties backupProperties) {
    this.featureGate = featureGate;
    this.databaseBackupService = databaseBackupService;
    this.backupProperties = backupProperties;
  }

  @Override
  public Path backupBeforeStartOfDay(LocalDateTime at) {
    return runAutoBackup(at, true);
  }

  @Override
  public Path backupBeforeEndOfDay(LocalDateTime at) {
    return runAutoBackup(at, false);
  }

  @Override
  public void enforceRetention() {
    Path dir = resolveAutoDir();
    if (!Files.isDirectory(dir)) {
      return;
    }

    int max = backupProperties.getRetentionMax();
    if (max < 1) {
      max = 1;
    }

    List<Path> autoFiles = listAutoSqlFilesNewestFirst(dir);
    if (autoFiles.size() <= max) {
      return;
    }

    for (Path stale : autoFiles.subList(max, autoFiles.size())) {
      try {
        Files.deleteIfExists(stale);
        log.info("Auto-backup lama dihapus (retensi): {}", stale.getFileName());
      } catch (IOException ex) {
        throw new ApiException(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Gagal menegakkan retensi auto-backup database. Periksa izin hapus di folder "
                + dir
                + ": "
                + safeMessage(ex));
      }
    }
  }

  private Path runAutoBackup(LocalDateTime at, boolean sod) {
    if (!featureGate.isBackupFeatureAllowed()) {
      log.info(
          "Auto-backup {} dilewati (lisensi bukan UNLOCKED).", sod ? "Start of Day" : "End of Day");
      return null;
    }
    if (at == null) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Waktu auto-backup database tidak valid.");
    }

    Path dir = resolveAutoDir();
    try {
      Files.createDirectories(dir);
    } catch (IOException ex) {
      String kind = sod ? "Start of Day" : "End of Day";
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          kind
              + " dibatalkan: tidak dapat menyiapkan folder auto-backup. Periksa ruang disk dan izin tulis di "
              + dir
              + ": "
              + safeMessage(ex));
    }

    String filename = sod ? BackupFilenames.sod(at) : BackupFilenames.eod(at);
    Path target = dir.resolve(filename).normalize();
    if (!target.startsWith(dir)) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Path file auto-backup database tidak valid.");
    }

    try {
      databaseBackupService.dumpToFile(target);
    } catch (ApiException ex) {
      String kind = sod ? "Start of Day" : "End of Day";
      throw new ApiException(
          ex.getStatus() != null ? ex.getStatus() : HttpStatus.INTERNAL_SERVER_ERROR,
          kind
              + " dibatalkan: auto-backup database gagal. "
              + ex.getMessage()
              + " Periksa ruang disk, koneksi PostgreSQL, dan perintah pg_dump.");
    }

    enforceRetention();
    log.info("Auto-backup {} berhasil: {}", sod ? "SOD" : "EOD", target.getFileName());
    return target;
  }

  private Path resolveAutoDir() {
    String raw = backupProperties.getAutoDir();
    if (raw == null || raw.isBlank()) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Direktori auto-backup belum dikonfigurasi (app.backup.auto-dir / BACKUP_AUTO_DIR).");
    }
    return Path.of(raw.trim()).toAbsolutePath().normalize();
  }

  private static List<Path> listAutoSqlFilesNewestFirst(Path dir) {
    try (Stream<Path> stream = Files.list(dir)) {
      return stream
          .filter(Files::isRegularFile)
          .filter(p -> BackupFilenames.isAutoSqlBackupFilename(p.getFileName().toString()))
          .sorted(Comparator.comparing(AutoDatabaseBackupServiceImpl::lastModifiedOrEpoch).reversed())
          .toList();
    } catch (IOException ex) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Gagal membaca folder auto-backup untuk retensi. Periksa izin folder "
              + dir
              + ": "
              + safeMessage(ex));
    }
  }

  private static FileTime lastModifiedOrEpoch(Path path) {
    try {
      return Files.getLastModifiedTime(path);
    } catch (IOException ex) {
      return FileTime.fromMillis(0L);
    }
  }

  private static String safeMessage(Throwable ex) {
    String m = ex.getMessage();
    return m == null || m.isBlank() ? ex.getClass().getSimpleName() : m;
  }
}
