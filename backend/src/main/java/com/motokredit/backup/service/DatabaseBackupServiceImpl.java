package com.motokredit.backup.service;

import com.motokredit.backup.BackupConstants;
import com.motokredit.backup.BackupFilenames;
import com.motokredit.backup.PostgresJdbcUrl;
import com.motokredit.backup.config.BackupProperties;
import com.motokredit.common.web.ApiException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Engine dump/restore PostgreSQL penuh via {@code pg_dump} / {@code psql}. Dump: {@code --clean
 * --if-exists --no-owner --no-acl}. Restore: {@code psql -v ON_ERROR_STOP=1 -f}. Juga daftar +
 * resolusi file auto-backup di server.
 */
@Service
public class DatabaseBackupServiceImpl implements DatabaseBackupService {

  static final String FLAG_CLEAN = "--clean";
  static final String FLAG_IF_EXISTS = "--if-exists";
  static final String FLAG_NO_OWNER = "--no-owner";
  static final String FLAG_NO_ACL = "--no-acl";
  static final String PSQL_ON_ERROR_STOP = "ON_ERROR_STOP=1";

  private final DataSourceProperties dataSourceProperties;
  private final BackupProperties backupProperties;
  private final PgDumpRunner pgDumpRunner;
  private final PsqlRunner psqlRunner;
  private final PostDatabaseRestoreSessionInvalidator sessionInvalidator;

  public DatabaseBackupServiceImpl(
      DataSourceProperties dataSourceProperties,
      BackupProperties backupProperties,
      PgDumpRunner pgDumpRunner,
      PsqlRunner psqlRunner,
      PostDatabaseRestoreSessionInvalidator sessionInvalidator) {
    this.dataSourceProperties = dataSourceProperties;
    this.backupProperties = backupProperties;
    this.pgDumpRunner = pgDumpRunner;
    this.psqlRunner = psqlRunner;
    this.sessionInvalidator = sessionInvalidator;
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
  public void restoreFrom(InputStream sql, String originalFilename, String confirmToken) {
    requireRestoreConfirmToken(confirmToken);
    requireSqlFilename(originalFilename);
    if (sql == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "File dump SQL wajib diunggah untuk restore database.");
    }

    Path tempFile = null;
    try {
      tempFile = Files.createTempFile("motokredit-restore-", BackupConstants.SQL_EXTENSION);
      long bytes;
      try (OutputStream out = Files.newOutputStream(tempFile)) {
        bytes = sql.transferTo(out);
      }
      if (bytes <= 0) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "File dump SQL kosong. Unggah file .sql yang valid.");
      }
      runRestore(tempFile);
      sessionInvalidator.invalidateAllSessions();
    } catch (ApiException ex) {
      throw ex;
    } catch (IOException ex) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Gagal menyiapkan file sementara untuk restore database: " + safeMessage(ex));
    } finally {
      if (tempFile != null) {
        deleteQuietly(tempFile);
      }
    }
  }

  @Override
  public List<AutoBackupEntry> listAutoBackups() {
    Path dir = resolveAutoDir();
    if (!Files.isDirectory(dir)) {
      return List.of();
    }

    try (Stream<Path> stream = Files.list(dir)) {
      return stream
          .filter(Files::isRegularFile)
          .filter(p -> BackupFilenames.isAutoSqlBackupFilename(p.getFileName().toString()))
          .sorted(Comparator.comparing(DatabaseBackupServiceImpl::lastModifiedOrEpoch).reversed())
          .map(DatabaseBackupServiceImpl::toAutoBackupEntry)
          .toList();
    } catch (IOException ex) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Gagal membaca daftar auto-backup database. Periksa izin folder " + dir + ".");
    }
  }

  @Override
  public Path resolveAutoBackupFile(String filename) {
    if (!BackupFilenames.isAutoSqlBackupFilename(filename)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Nama file auto-backup tidak valid. Hanya file backup-sod-*.sql / backup-eod-*.sql.");
    }
    String safeName = filename.trim();
    if (safeName.contains("/") || safeName.contains("\\") || safeName.contains("..")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nama file auto-backup tidak valid.");
    }

    Path dir = resolveAutoDir();
    Path target = dir.resolve(safeName).normalize();
    if (!target.startsWith(dir)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nama file auto-backup tidak valid.");
    }
    if (!Files.isRegularFile(target)) {
      throw new ApiException(
          HttpStatus.NOT_FOUND, "File auto-backup tidak ditemukan: " + safeName);
    }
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

  private static AutoBackupEntry toAutoBackupEntry(Path path) {
    long size = 0L;
    long modified = 0L;
    try {
      size = Files.size(path);
    } catch (IOException ignored) {
      // biarkan 0
    }
    try {
      modified = Files.getLastModifiedTime(path).toMillis();
    } catch (IOException ignored) {
      // biarkan 0
    }
    return new AutoBackupEntry(path.getFileName().toString(), size, modified);
  }

  private static FileTime lastModifiedOrEpoch(Path path) {
    try {
      return Files.getLastModifiedTime(path);
    } catch (IOException ex) {
      return FileTime.fromMillis(0L);
    }
  }

  /** Validasi token konfirmasi restore (harus persis {@code RESTORE}). */
  static void requireRestoreConfirmToken(String confirmToken) {
    if (!BackupConstants.RESTORE_CONFIRM_TOKEN.equals(confirmToken)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Konfirmasi restore tidak valid. Ketik persis RESTORE untuk melanjutkan.");
    }
  }

  /** Validasi nama file unggahan harus berakhiran {@code .sql}. */
  static void requireSqlFilename(String originalFilename) {
    if (!isSqlFilename(originalFilename)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "File restore harus berformat .sql. Unggah dump PostgreSQL yang valid.");
    }
  }

  static boolean isSqlFilename(String originalFilename) {
    if (originalFilename == null || originalFilename.isBlank()) {
      return false;
    }
    String name = originalFilename.trim().replace('\\', '/');
    int slash = name.lastIndexOf('/');
    if (slash >= 0) {
      name = name.substring(slash + 1);
    }
    if (name.isBlank() || name.contains("..")) {
      return false;
    }
    return name.toLowerCase(Locale.ROOT).endsWith(BackupConstants.SQL_EXTENSION);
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
      throw mapDumpStartFailure(ex);
    }

    if (exit != 0) {
      throw mapDumpFailure(exit, stderr.toString());
    }
  }

  private void runRestore(Path sqlFile) {
    PostgresJdbcUrl jdbc = PostgresJdbcUrl.parse(dataSourceProperties.getUrl());
    String username = dataSourceProperties.getUsername();
    String password = dataSourceProperties.getPassword();
    if (username == null || username.isBlank()) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Username database tidak dikonfigurasi. Periksa spring.datasource.username / POSTGRES_USER.");
    }

    List<String> command = buildPsqlCommand(jdbc, username, sqlFile);
    Map<String, String> env =
        password == null ? Map.of() : Map.of("PGPASSWORD", password);

    StringBuilder stderr = new StringBuilder();
    int exit;
    try {
      exit = psqlRunner.run(command, env, stderr);
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Restore database dibatalkan (interrupted).");
    } catch (IOException ex) {
      throw mapPsqlStartFailure(ex);
    }

    if (exit != 0) {
      throw mapRestoreFailure(exit, stderr.toString());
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

  List<String> buildPsqlCommand(PostgresJdbcUrl jdbc, String username, Path sqlFile) {
    String psql = backupProperties.getPsqlCommand();
    if (psql == null || psql.isBlank()) {
      psql = "psql";
    }
    List<String> command = new ArrayList<>();
    command.add(psql.trim());
    command.add("-h");
    command.add(jdbc.host());
    command.add("-p");
    command.add(Integer.toString(jdbc.port()));
    command.add("-U");
    command.add(username);
    command.add("-d");
    command.add(jdbc.database());
    command.add("-v");
    command.add(PSQL_ON_ERROR_STOP);
    command.add("-f");
    command.add(sqlFile.toAbsolutePath().toString());
    return command;
  }

  static ApiException mapDumpStartFailure(IOException ex) {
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

  static ApiException mapPsqlStartFailure(IOException ex) {
    String msg = safeMessage(ex).toLowerCase(Locale.ROOT);
    if (msg.contains("cannot run program")
        || msg.contains("no such file")
        || msg.contains("error=2")
        || msg.contains("the system cannot find the file")
        || msg.contains("createprocess error=2")) {
      return new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Perintah psql tidak ditemukan. Pasang PostgreSQL client tools di server, atau setel app.backup.psql-command / PSQL_COMMAND.");
    }
    if (msg.contains("permission denied") || msg.contains("access is denied")) {
      return new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Tidak punya izin menjalankan psql. Periksa izin eksekusi di server.");
    }
    return new ApiException(
        HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menjalankan psql: " + safeMessage(ex));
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

  static ApiException mapRestoreFailure(int exitCode, String stderr) {
    String err = stderr == null ? "" : stderr;
    String lower = err.toLowerCase(Locale.ROOT);

    if (lower.contains("password authentication failed")
        || lower.contains("authentication failed")
        || lower.contains("fe_sendauth")
        || lower.contains("no password supplied")) {
      return new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Autentikasi database gagal saat restore. Periksa kredensial PostgreSQL.");
    }
    if (lower.contains("could not connect")
        || lower.contains("connection refused")
        || lower.contains("timeout expired")
        || lower.contains("server closed the connection")
        || lower.contains("name or service not known")
        || lower.contains("no route to host")) {
      return new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Tidak dapat terhubung ke database saat restore. Pastikan PostgreSQL berjalan dan DATABASE_URL benar.");
    }
    if (lower.contains("permission denied") || lower.contains("could not open")) {
      return new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Gagal membaca file dump SQL saat restore. Periksa izin file sementara di server.");
    }

    String detail = err.isBlank() ? ("exit code " + exitCode) : trimForMessage(err);
    return new ApiException(
        HttpStatus.INTERNAL_SERVER_ERROR,
        "Restore database gagal. Database mungkin dalam kondisi tidak lengkap — jangan anggap sukses. Detail: "
            + detail);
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
      // partial dump / temp restore sebaiknya dibersihkan best-effort
    }
  }
}
