package com.motokredit.backup.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.backup.BackupConstants;
import com.motokredit.backup.PostgresJdbcUrl;
import com.motokredit.backup.config.BackupProperties;
import com.motokredit.common.web.ApiException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.http.HttpStatus;

class DatabaseBackupServiceImplTest {

  private DataSourceProperties dataSourceProperties;
  private BackupProperties backupProperties;
  private AtomicReference<List<String>> lastCommand;
  private AtomicReference<Map<String, String>> lastEnv;
  private AtomicBoolean sessionsInvalidated;

  @BeforeEach
  void setUp() {
    dataSourceProperties = new DataSourceProperties();
    dataSourceProperties.setUrl("jdbc:postgresql://localhost:8888/motokredit");
    dataSourceProperties.setUsername("motokredit");
    dataSourceProperties.setPassword("secret-pass");
    backupProperties = new BackupProperties();
    lastCommand = new AtomicReference<>();
    lastEnv = new AtomicReference<>();
    sessionsInvalidated = new AtomicBoolean(false);
  }

  @Test
  void buildCommandIncludesLockedFlagsAndConnection() {
    DatabaseBackupServiceImpl service = newService((cmd, env, out, err) -> 0, okPsql());
    List<String> command =
        service.buildPgDumpCommand(
            PostgresJdbcUrl.parse(dataSourceProperties.getUrl()),
            dataSourceProperties.getUsername());

    assertEquals("pg_dump", command.get(0));
    assertTrue(command.contains("-h"));
    assertTrue(command.contains("localhost"));
    assertTrue(command.contains("-p"));
    assertTrue(command.contains("8888"));
    assertTrue(command.contains("-U"));
    assertTrue(command.contains("motokredit"));
    assertTrue(command.contains("-d"));
    assertTrue(command.contains(DatabaseBackupServiceImpl.FLAG_CLEAN));
    assertTrue(command.contains(DatabaseBackupServiceImpl.FLAG_IF_EXISTS));
    assertTrue(command.contains(DatabaseBackupServiceImpl.FLAG_NO_OWNER));
    assertTrue(command.contains(DatabaseBackupServiceImpl.FLAG_NO_ACL));
  }

  @Test
  void dumpToWritesStdoutAndPassesPasswordEnv() throws Exception {
    byte[] payload = "-- dump contents\n".getBytes(StandardCharsets.UTF_8);
    DatabaseBackupServiceImpl service =
        newService(
            (cmd, env, out, err) -> {
              lastCommand.set(cmd);
              lastEnv.set(env);
              out.write(payload);
              return 0;
            },
            okPsql());

    ByteArrayOutputStream sink = new ByteArrayOutputStream();
    service.dumpTo(sink);

    assertArrayEquals(payload, sink.toByteArray());
    assertEquals("secret-pass", lastEnv.get().get("PGPASSWORD"));
    assertTrue(lastCommand.get().contains(DatabaseBackupServiceImpl.FLAG_CLEAN));
  }

  @Test
  void dumpToFileCreatesParentAndWritesBytes(@TempDir Path tempDir) throws Exception {
    byte[] payload = "CREATE TABLE license_state();".getBytes(StandardCharsets.UTF_8);
    DatabaseBackupServiceImpl service =
        newService(
            (cmd, env, out, err) -> {
              out.write(payload);
              return 0;
            },
            okPsql());

    Path target = tempDir.resolve("auto").resolve("backup-sod-20261110-080509.sql");
    service.dumpToFile(target);

    assertTrue(Files.isRegularFile(target));
    assertArrayEquals(payload, Files.readAllBytes(target));
  }

  @Test
  void dumpToFileDeletesPartialOnFailure(@TempDir Path tempDir) throws Exception {
    DatabaseBackupServiceImpl service =
        newService(
            (cmd, env, out, err) -> {
              out.write("partial".getBytes(StandardCharsets.UTF_8));
              err.append("password authentication failed for user \"motokredit\"");
              return 1;
            },
            okPsql());

    Path target = tempDir.resolve("broken.sql");
    ApiException ex = assertThrows(ApiException.class, () -> service.dumpToFile(target));
    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatus());
    assertTrue(ex.getMessage().contains("Autentikasi database gagal"));
    assertFalse(Files.exists(target));
  }

  @Test
  void mapsMissingPgDumpToIndonesianMessage() {
    DatabaseBackupServiceImpl service =
        newService(
            (cmd, env, out, err) -> {
              throw new IOException("Cannot run program \"pg_dump\": CreateProcess error=2");
            },
            okPsql());

    ApiException ex =
        assertThrows(ApiException.class, () -> service.dumpTo(new ByteArrayOutputStream()));
    assertTrue(ex.getMessage().contains("pg_dump tidak ditemukan"));
  }

  @Test
  void mapsConnectionFailureFromStderr() {
    ApiException ex =
        DatabaseBackupServiceImpl.mapDumpFailure(
            2,
            "pg_dump: error: connection to server at \"db\" failed: Connection refused");
    assertTrue(ex.getMessage().contains("Tidak dapat terhubung ke database"));
  }

  @Test
  void restoreRejectsWrongConfirmToken() {
    DatabaseBackupServiceImpl service = newService(okDump(), okPsql());
    InputStream sql = new ByteArrayInputStream("-- ok\n".getBytes(StandardCharsets.UTF_8));

    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.restoreFrom(sql, "backup.sql", "restore"));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().contains("Ketik persis RESTORE"));
    assertFalse(sessionsInvalidated.get());
  }

  @Test
  void restoreRejectsNullConfirmToken() {
    DatabaseBackupServiceImpl service = newService(okDump(), okPsql());
    InputStream sql = new ByteArrayInputStream("-- ok\n".getBytes(StandardCharsets.UTF_8));

    ApiException ex =
        assertThrows(
            ApiException.class, () -> service.restoreFrom(sql, "backup.sql", null));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().contains("Konfirmasi restore tidak valid"));
  }

  @Test
  void restoreRejectsNonSqlFilename() {
    DatabaseBackupServiceImpl service = newService(okDump(), okPsql());
    InputStream sql = new ByteArrayInputStream("-- ok\n".getBytes(StandardCharsets.UTF_8));

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.restoreFrom(
                    sql, "backup.zip", BackupConstants.RESTORE_CONFIRM_TOKEN));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().contains(".sql"));
    assertFalse(sessionsInvalidated.get());
  }

  @Test
  void restoreRejectsBlankFilename() {
    DatabaseBackupServiceImpl service = newService(okDump(), okPsql());
    InputStream sql = new ByteArrayInputStream("-- ok\n".getBytes(StandardCharsets.UTF_8));

    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.restoreFrom(sql, "  ", BackupConstants.RESTORE_CONFIRM_TOKEN));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
  }

  @Test
  void restoreRejectsEmptySqlStream() {
    DatabaseBackupServiceImpl service = newService(okDump(), okPsql());
    InputStream sql = new ByteArrayInputStream(new byte[0]);

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.restoreFrom(
                    sql, "dump.sql", BackupConstants.RESTORE_CONFIRM_TOKEN));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().contains("kosong"));
    assertFalse(sessionsInvalidated.get());
  }

  @Test
  void restoreRejectsNullStream() {
    DatabaseBackupServiceImpl service = newService(okDump(), okPsql());
    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.restoreFrom(
                    null, "dump.sql", BackupConstants.RESTORE_CONFIRM_TOKEN));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
  }

  @Test
  void isSqlFilenameAcceptsCommonCases() {
    assertTrue(DatabaseBackupServiceImpl.isSqlFilename("backup.sql"));
    assertTrue(DatabaseBackupServiceImpl.isSqlFilename("BACKUP.SQL"));
    assertTrue(DatabaseBackupServiceImpl.isSqlFilename("C:\\tmp\\motokredit-dump.sql"));
    assertFalse(DatabaseBackupServiceImpl.isSqlFilename("backup.zip"));
    assertFalse(DatabaseBackupServiceImpl.isSqlFilename(null));
    assertFalse(DatabaseBackupServiceImpl.isSqlFilename(""));
  }

  @Test
  void restoreRunsPsqlWithOnErrorStopAndInvalidatesSessions() {
    DatabaseBackupServiceImpl service =
        newService(
            okDump(),
            (cmd, env, err) -> {
              lastCommand.set(cmd);
              lastEnv.set(env);
              return 0;
            });

    InputStream sql =
        new ByteArrayInputStream(
            "CREATE TABLE license_state();\n".getBytes(StandardCharsets.UTF_8));
    service.restoreFrom(sql, "restore-full.sql", BackupConstants.RESTORE_CONFIRM_TOKEN);

    assertEquals("secret-pass", lastEnv.get().get("PGPASSWORD"));
    assertEquals("psql", lastCommand.get().get(0));
    assertTrue(lastCommand.get().contains("-v"));
    assertTrue(lastCommand.get().contains(DatabaseBackupServiceImpl.PSQL_ON_ERROR_STOP));
    assertTrue(lastCommand.get().contains("-f"));
    assertTrue(sessionsInvalidated.get());
  }

  @Test
  void restoreFailureDoesNotInvalidateSessionsAndSurfacesIndonesianError() {
    DatabaseBackupServiceImpl service =
        newService(
            okDump(),
            (cmd, env, err) -> {
              err.append("ERROR: syntax error at or near \"BOGUS\"");
              return 3;
            });

    InputStream sql = new ByteArrayInputStream("-- bad\n".getBytes(StandardCharsets.UTF_8));
    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.restoreFrom(
                    sql, "bad.sql", BackupConstants.RESTORE_CONFIRM_TOKEN));
    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatus());
    assertTrue(ex.getMessage().contains("Restore database gagal"));
    assertTrue(ex.getMessage().contains("jangan anggap sukses"));
    assertFalse(sessionsInvalidated.get());
  }

  @Test
  void mapsMissingPsqlToIndonesianMessage() {
    DatabaseBackupServiceImpl service =
        newService(
            okDump(),
            (cmd, env, err) -> {
              throw new IOException("Cannot run program \"psql\": CreateProcess error=2");
            });

    InputStream sql = new ByteArrayInputStream("-- ok\n".getBytes(StandardCharsets.UTF_8));
    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.restoreFrom(
                    sql, "ok.sql", BackupConstants.RESTORE_CONFIRM_TOKEN));
    assertTrue(ex.getMessage().contains("psql tidak ditemukan"));
    assertFalse(sessionsInvalidated.get());
  }

  @Test
  void listAutoBackupsNewestFirst(@TempDir Path tempDir) throws Exception {
    Path auto = tempDir.resolve("auto");
    Files.createDirectories(auto);
    Path older = auto.resolve("backup-sod-20261101-010000.sql");
    Path newer = auto.resolve("backup-eod-20261102-020000.sql");
    Path ignored = auto.resolve("notes.txt");
    Files.writeString(older, "-- older");
    Thread.sleep(15);
    Files.writeString(newer, "-- newer");
    Files.writeString(ignored, "ignore");
    backupProperties.setAutoDir(auto.toString());

    DatabaseBackupServiceImpl service = newService(okDump(), okPsql());
    List<DatabaseBackupService.AutoBackupEntry> listed = service.listAutoBackups();

    assertEquals(2, listed.size());
    assertEquals("backup-eod-20261102-020000.sql", listed.get(0).filename());
    assertEquals("backup-sod-20261101-010000.sql", listed.get(1).filename());
    assertTrue(listed.get(0).sizeBytes() > 0);

    Path resolved = service.resolveAutoBackupFile("backup-sod-20261101-010000.sql");
    assertEquals(older.toAbsolutePath().normalize(), resolved.toAbsolutePath().normalize());

    ApiException missing =
        assertThrows(
            ApiException.class, () -> service.resolveAutoBackupFile("backup-sod-20990101-000000.sql"));
    assertEquals(HttpStatus.NOT_FOUND, missing.getStatus());

    ApiException badName =
        assertThrows(ApiException.class, () -> service.resolveAutoBackupFile("../secret.sql"));
    assertEquals(HttpStatus.BAD_REQUEST, badName.getStatus());
  }

  @Test
  void listAutoBackupsEmptyWhenDirMissing(@TempDir Path tempDir) {
    backupProperties.setAutoDir(tempDir.resolve("missing-auto").toString());
    DatabaseBackupServiceImpl service = newService(okDump(), okPsql());
    assertTrue(service.listAutoBackups().isEmpty());
  }

  private PgDumpRunner okDump() {
    return (cmd, env, out, err) -> 0;
  }

  private PsqlRunner okPsql() {
    return (cmd, env, err) -> 0;
  }

  private DatabaseBackupServiceImpl newService(PgDumpRunner dumpRunner, PsqlRunner psqlRunner) {
    return new DatabaseBackupServiceImpl(
        dataSourceProperties,
        backupProperties,
        dumpRunner,
        psqlRunner,
        () -> sessionsInvalidated.set(true));
  }
}
