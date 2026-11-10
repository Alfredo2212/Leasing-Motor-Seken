package com.motokredit.backup.service;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Path;
import java.util.List;

/**
 * Backup / restore database PostgreSQL penuh (pg_dump / psql).
 *
 * <p>Dump (Phase 2): {@link #dumpTo} / {@link #dumpToFile}. Restore (Phase 3): {@link
 * #restoreFrom}. Daftar auto: fase berikutnya.
 */
public interface DatabaseBackupService {

  /**
   * Dump penuh ke stream unduhan browser (manual).
   *
   * <p>Flag: {@code --clean --if-exists --no-owner --no-acl}. Termasuk seluruh DB ({@code
   * license_state} ikut).
   */
  void dumpTo(OutputStream out);

  /**
   * Restore penuh dari stream unggahan {@code .sql} (replace). Lisensi & business day mengikuti
   * isi dump.
   *
   * <p>Wajib {@code confirmToken} persis {@code RESTORE}. Setelah sukses, sesi dilacak di-invalidate
   * (force re-login); wiring respons HTTP/login message di fase API.
   *
   * @param sql isi file dump
   * @param originalFilename nama file asli (validasi ekstensi {@code .sql})
   * @param confirmToken harus sama dengan token konfirmasi restore
   */
  void restoreFrom(InputStream sql, String originalFilename, String confirmToken);

  /**
   * Tulis dump penuh ke path file di server (dipakai auto SOD/EOD di fase berikutnya).
   *
   * @param targetFile path file tujuan, biasanya di bawah direktori auto-backup
   */
  void dumpToFile(Path targetFile);

  /**
   * Daftar file auto-backup SQL di server (terbaru dulu), untuk halaman Backup Database.
   *
   * <p>Restore dari daftar ini tidak one-click; restore tetap lewat unggah di Restore Database.
   */
  List<AutoBackupEntry> listAutoBackups();

  /**
   * Resolusi path file auto-backup untuk unduhan. Nama harus valid (prefiks SOD/EOD + {@code .sql})
   * dan berada di dalam direktori auto.
   */
  Path resolveAutoBackupFile(String filename);

  /** Metadata ringkas satu file auto-backup. */
  record AutoBackupEntry(String filename, long sizeBytes, long lastModifiedEpochMs) {}
}
