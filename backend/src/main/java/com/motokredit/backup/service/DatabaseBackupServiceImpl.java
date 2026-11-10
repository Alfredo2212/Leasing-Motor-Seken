package com.motokredit.backup.service;

import com.motokredit.backup.PostgresJdbcUrl;
import com.motokredit.backup.config.BackupProperties;
import com.motokredit.backup.service.stub.NotImplementedBackupSupport;
import com.motokredit.common.web.ApiException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Engine dump PostgreSQL penuh via {@code pg_dump} ({@code --clean --if-exists --no-owner
 * --no-acl}). Restore / daftar auto-backup: fase berikutnya.
 */
@Service
public class DatabaseBackupServiceImpl implements DatabaseBackupService {

  static final String FLAG_CLEAN = "--clean";
  static final String FLAG_IF_EXISTS = "--if-exists";
  static final String FLAG_NO_OWNER = "--no-owner";
  static final String FLAG_NO_ACL = "--no-acl";

  private final DataSourceProperties dataSourceProperties;
  private final BackupProperties backupProperties;
  private final PgDumpRunner pgDumpRunner;

  public DatabaseBackupServiceImpl(
      DataSourceProperties dataSourceProperties,
      BackupProperties backupProperties,
      PgDumpRunner pgDumpRunner) {
    this.dataSourceProperties = dataSourceProperties;
    this.backupProperties = backupProperties;
    this.pgDumpRunner = pgDumpRunner;
  }

  @Override
  public void dumpTo(OutputStream out) {
    if (out == null) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Stream unduhan backup tidak valid.");
    }
    runDump(out);
  }

  @Override
  public void dumpToFile(Path targetFile) {
    if (targetFile == null) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Path file backup database tidak valid.");
    }
    try {
      Path parent = targetFile.getParent();
      if (parent != null) {
        Files.createDirectories(parent);
      }
    } catch (IOException ex) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Gagal menyiapkan folder backup database. Periksa izin tulis: " + safeMessage(ex));
    }

    boolean success = false;
    try (OutputStream out = Files.newOutputStream(targetFile)) {
      runDump(out);
      success = true;
    } catch (IOException ex) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Gagal menulis file backup database. Periksa ruang disk dan izin folder.");
    } finally {
      if (!success) {
        deleteQuietly(targetFile);
      }
    }
  }

  @Override
  public void restoreFrom(InputStream sql) {
    throw NotImplementedBackupSupport.notImplemented(
        "restore database dari unggahan", "fase restore");
  }

  @Override
  public List<AutoBackupEntry> listAutoBackups() {
    throw NotImplementedBackupSupport.notImplemented(
        "daftar auto-backup", "fase daftar + unduh auto-backup");
  }

  private void runDump(OutputStream out) {
    PostgresJdbcUrl jdbc = PostgresJdbcUrl.parse(dataSourceProperties.getUrl());
    String username = dataSourceProperties.getUsername();
    String password = dataSourceProperties.getPassword();
    if (username == null || username.isBlank()) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Username database tidak dikonfigurasi. Periksa spring.datasource.username / POSTGRES_USER.");
    }

    List<String> command = buildPgDumpCommand(jdbc, username);
    Map<String, String> env =
        password == null ? Map.of() : Map.of("PGPASSWORD", password);

    StringBuilder stderr = new StringBuilder();
    int exit;
    try {
      exit = pgDumpRunner.run(command, env, out, stderr);
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Backup database dibatalkan (interrupted).");
    } catch (IOException ex) {
      throw mapStartFailure(ex);
    }

    if (exit != 0) {
      throw mapDumpFailure(exit, stderr.toString());
    }
  }

  List<String> buildPgDumpCommand(PostgresJdbcUrl jdbc, String username) {
    String pgDump = backupProperties.getPgDumpCommand();
    if (pgDump == null || pgDump.isBlank()) {
      pgDump = "pg_dump";
    }
    List<String> command = new ArrayList<>();
    command.add(pgDump.trim());
    command.add("-h");
    command.add(jdbc.host());
    command.add("-p");
    command.add(Integer.toString(jdbc.port()));
    command.add("-U");
    command.add(username);
    command.add("-d");
    command.add(jdbc.database());
    command.add(FLAG_CLEAN);
    command.add(FLAG_IF_EXISTS);
    command.add(FLAG_NO_OWNER);
    command.add(FLAG_NO_ACL);
    return command;
  }

  static ApiException mapStartFailure(IOException ex) {
    String msg = safeMessage(ex).toLowerCase(Locale.ROOT);
    if (msg.contains("cannot run program")
        || msg.contains("no such file")
        || msg.contains("error=2")
        || msg.contains("the system cannot find the file")
        || msg.contains("createprocess error=2")) {
      return new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Perintah pg_dump tidak ditemukan. Pasang PostgreSQL client tools di server, atau setel app.backup.pg-dump-command / PG_DUMP_COMMAND.");
    }
    if (msg.contains("permission denied") || msg.contains("access is denied")) {
      return new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Tidak punya izin menjalankan pg_dump. Periksa izin eksekusi di server.");
    }
    return new ApiException(
        HttpStatus.INTERNAL_SERVER_ERROR,
        "Gagal menjalankan pg_dump: " + safeMessage(ex));
  }

  static ApiException mapDumpFailure(int exitCode, String stderr) {
    String err = stderr == null ? "" : stderr;
    String lower = err.toLowerCase(Locale.ROOT);

    if (lower.contains("password authentication failed")
        || lower.contains("authentication failed")
        || lower.contains("fe_sendauth")
        || lower.contains("no password supplied")) {
      return new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Autentikasi database gagal saat membuat backup. Periksa kredensial PostgreSQL.");
    }
    if (lower.contains("could not connect")
        || lower.contains("connection refused")
        || lower.contains("timeout expired")
        || lower.contains("server closed the connection")
        || lower.contains("name or service not known")
        || lower.contains("no route to host")) {
      return new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Tidak dapat terhubung ke database saat membuat backup. Pastikan PostgreSQL berjalan dan DATABASE_URL benar.");
    }
    if (lower.contains("no space left")
        || lower.contains("disk full")
        || lower.contains("not enough space")) {
      return new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Gagal menulis backup database: ruang disk tidak cukup.");
    }
    if (lower.contains("permission denied") || lower.contains("could not open")) {
      return new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Gagal menulis file backup database. Periksa ruang disk dan izin folder.");
    }

    String detail = err.isBlank() ? ("exit code " + exitCode) : trimForMessage(err);
    return new ApiException(
        HttpStatus.INTERNAL_SERVER_ERROR, "Gagal membuat backup database. Detail: " + detail);
  }

  private static String trimForMessage(String stderr) {
    String oneLine = stderr.replace('\r', ' ').replace('\n', ' ').trim();
    if (oneLine.length() > 300) {
      return oneLine.substring(0, 300) + "…";
    }
    return oneLine;
  }

  private static String safeMessage(Throwable ex) {
    String m = ex.getMessage();
    return m == null || m.isBlank() ? ex.getClass().getSimpleName() : m;
  }

  private static void deleteQuietly(Path path) {
    try {
      Files.deleteIfExists(path);
    } catch (IOException ignored) {
      // partial dump sebaiknya dibersihkan best-effort
    }
  }
}
