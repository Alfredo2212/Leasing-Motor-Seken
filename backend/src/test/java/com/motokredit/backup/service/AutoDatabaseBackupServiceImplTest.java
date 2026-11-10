package com.motokredit.backup.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.motokredit.backup.BackupConstants;
import com.motokredit.backup.BackupFilenames;
import com.motokredit.backup.config.BackupProperties;
import com.motokredit.common.web.ApiException;
import com.motokredit.license.LicensePhase;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;

class AutoDatabaseBackupServiceImplTest {

  @TempDir Path tempDir;

  @Mock BackupFeatureGate featureGate;
  @Mock DatabaseBackupService databaseBackupService;

  private BackupProperties properties;
  private AutoDatabaseBackupServiceImpl service;

  @BeforeEach
  void setUp() {
    MockitoAnnotations.openMocks(this);
    properties = new BackupProperties();
    properties.setAutoDir(tempDir.resolve("auto").toString());
    properties.setRetentionMax(BackupConstants.AUTO_RETENTION_MAX);
    service = new AutoDatabaseBackupServiceImpl(featureGate, databaseBackupService, properties);
  }

  @ParameterizedTest
  @EnumSource(
      value = LicensePhase.class,
      names = {"PRE_TRIAL", "TRIAL", "LOCKED"})
  void skipsWhenLicenseNotUnlocked(LicensePhase ignoredPhase) {
    when(featureGate.isBackupFeatureAllowed()).thenReturn(false);
    LocalDateTime at = LocalDateTime.of(2026, 11, 10, 8, 0, 0);

    assertNull(service.backupBeforeStartOfDay(at));
    assertNull(service.backupBeforeEndOfDay(at));
    verify(databaseBackupService, never()).dumpToFile(any());
    assertFalse(Files.exists(tempDir.resolve("auto")));
  }

  @Test
  void writesSodFileWhenUnlocked() throws Exception {
    when(featureGate.isBackupFeatureAllowed()).thenReturn(true);
    LocalDateTime at = LocalDateTime.of(2026, 11, 10, 8, 5, 9);
    stubDumpWritesPayload();

    Path written = service.backupBeforeStartOfDay(at);

    Path expected =
        tempDir.resolve("auto").resolve(BackupFilenames.sod(at)).toAbsolutePath().normalize();
    assertEquals(expected, written.toAbsolutePath().normalize());
    assertTrue(Files.isRegularFile(expected));
    assertEquals("dump-ok", Files.readString(expected));
    verify(databaseBackupService).dumpToFile(expected);
  }

  @Test
  void writesEodFileWhenUnlocked() throws Exception {
    when(featureGate.isBackupFeatureAllowed()).thenReturn(true);
    LocalDateTime at = LocalDateTime.of(2026, 11, 10, 17, 30, 0);
    stubDumpWritesPayload();

    Path written = service.backupBeforeEndOfDay(at);

    Path expected =
        tempDir.resolve("auto").resolve(BackupFilenames.eod(at)).toAbsolutePath().normalize();
    assertEquals(expected, written.toAbsolutePath().normalize());
    assertTrue(Files.isRegularFile(expected));
    verify(databaseBackupService).dumpToFile(expected);
  }

  @Test
  void dumpFailureBlocksWithIndonesianMessage() {
    when(featureGate.isBackupFeatureAllowed()).thenReturn(true);
    doThrow(
            new ApiException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Perintah pg_dump tidak ditemukan. Pasang PostgreSQL client tools di server."))
        .when(databaseBackupService)
        .dumpToFile(any());

    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.backupBeforeStartOfDay(LocalDateTime.of(2026, 11, 10, 8, 0, 0)));

    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatus());
    assertTrue(ex.getMessage().contains("Start of Day dibatalkan"));
    assertTrue(ex.getMessage().contains("auto-backup database gagal"));
    assertTrue(ex.getMessage().contains("pg_dump tidak ditemukan"));
    assertTrue(ex.getMessage().contains("ruang disk"));
  }

  @Test
  void eodDumpFailureBlocksWithIndonesianMessage() {
    when(featureGate.isBackupFeatureAllowed()).thenReturn(true);
    doThrow(
            new ApiException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Gagal menulis backup database: ruang disk tidak cukup."))
        .when(databaseBackupService)
        .dumpToFile(any());

    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.backupBeforeEndOfDay(LocalDateTime.of(2026, 11, 10, 17, 0, 0)));

    assertTrue(ex.getMessage().contains("End of Day dibatalkan"));
    assertTrue(ex.getMessage().contains("ruang disk tidak cukup"));
  }

  @Test
  void enforceRetentionKeepsNewestOnly() throws Exception {
    when(featureGate.isBackupFeatureAllowed()).thenReturn(true);
    properties.setRetentionMax(3);
    Path auto = tempDir.resolve("auto");
    Files.createDirectories(auto);

    Path oldest = auto.resolve("backup-sod-20261101-010000.sql");
    Path mid = auto.resolve("backup-eod-20261102-020000.sql");
    Path newest = auto.resolve("backup-sod-20261103-030000.sql");
    Path extra = auto.resolve("backup-eod-20261104-040000.sql");
    Path manualIgnored = auto.resolve("manual-download.sql");

    Files.writeString(oldest, "1");
    Thread.sleep(15);
    Files.writeString(mid, "2");
    Thread.sleep(15);
    Files.writeString(newest, "3");
    Thread.sleep(15);
    Files.writeString(extra, "4");
    Files.writeString(manualIgnored, "manual");

    stubDumpWritesPayload();
    service.backupBeforeEndOfDay(LocalDateTime.of(2026, 11, 10, 18, 0, 0));

    // 3 retensi + file baru = prune ke 3 auto terbaru; manual tidak dihitung.
    long autoCount =
        Files.list(auto)
            .filter(Files::isRegularFile)
            .filter(p -> BackupFilenames.isAutoSqlBackupFilename(p.getFileName().toString()))
            .count();
    assertEquals(3, autoCount);
    assertTrue(Files.exists(manualIgnored));
    assertFalse(Files.exists(oldest));
  }

  @Test
  void enforceRetentionAlonePrunesWithoutDump() throws Exception {
    properties.setRetentionMax(2);
    Path auto = tempDir.resolve("auto");
    Files.createDirectories(auto);
    Path a = auto.resolve("backup-sod-20261101-010000.sql");
    Path b = auto.resolve("backup-eod-20261102-020000.sql");
    Path c = auto.resolve("backup-sod-20261103-030000.sql");
    Files.writeString(a, "a");
    Thread.sleep(15);
    Files.writeString(b, "b");
    Thread.sleep(15);
    Files.writeString(c, "c");

    service.enforceRetention();

    assertFalse(Files.exists(a));
    assertTrue(Files.exists(b));
    assertTrue(Files.exists(c));
    verify(databaseBackupService, never()).dumpToFile(any());
  }

  @Test
  void enforceRetentionPrunesExactlyTo100Newest() throws Exception {
    assertEquals(100, BackupConstants.AUTO_RETENTION_MAX);
    properties.setRetentionMax(BackupConstants.AUTO_RETENTION_MAX);
    Path auto = tempDir.resolve("auto");
    Files.createDirectories(auto);

    Instant base = Instant.parse("2026-01-01T00:00:00Z");
    List<Path> created = new ArrayList<>();
    for (int i = 0; i < 105; i++) {
      boolean sod = i % 2 == 0;
      String name =
          (sod ? BackupConstants.AUTO_SOD_PREFIX : BackupConstants.AUTO_EOD_PREFIX)
              + String.format("202601%02d-%06d", (i % 28) + 1, i)
              + BackupConstants.SQL_EXTENSION;
      Path file = auto.resolve(name);
      Files.writeString(file, Integer.toString(i));
      Files.setLastModifiedTime(file, FileTime.from(base.plusSeconds(i)));
      created.add(file);
    }
    Path manualIgnored = auto.resolve("xentrix-database-manual.sql");
    Files.writeString(manualIgnored, "manual");

    service.enforceRetention();

    long autoCount =
        Files.list(auto)
            .filter(Files::isRegularFile)
            .filter(p -> BackupFilenames.isAutoSqlBackupFilename(p.getFileName().toString()))
            .count();
    assertEquals(100, autoCount);
    assertTrue(Files.exists(manualIgnored));
    for (int i = 0; i < 5; i++) {
      assertFalse(Files.exists(created.get(i)), "file lama index " + i + " harus terhapus");
    }
    for (int i = 5; i < 105; i++) {
      assertTrue(Files.exists(created.get(i)), "file baru index " + i + " harus tetap ada");
    }
    verify(databaseBackupService, never()).dumpToFile(any());
  }

  private void stubDumpWritesPayload() {
    doAnswer(
            invocation -> {
              Path target = invocation.getArgument(0);
              Files.createDirectories(target.getParent());
              Files.writeString(target, "dump-ok", StandardCharsets.UTF_8);
              return null;
            })
        .when(databaseBackupService)
        .dumpToFile(any());
  }
}
