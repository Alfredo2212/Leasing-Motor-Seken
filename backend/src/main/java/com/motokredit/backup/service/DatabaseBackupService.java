package com.motokredit.backup.service;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Path;
import java.util.List;

/**
 * Backup / restore database PostgreSQL penuh (pg_dump / psql).
 *
 * <p>Implementasi nyata: fase berikutnya (dump/restore + REST). Phase 1 hanya kerangka.
 */
public interface DatabaseBackupService {

  /**
   * Dump penuh ke stream unduhan browser (manual).
   *
   * <p>Flag target: {@code --clean --if-exists --no-owner --no-acl}. Termasuk {@code license_state}.
   */
  void dumpTo(OutputStream out);

  /**
   * Restore penuh dari stream unggahan {@code .sql} (replace). Lisensi & business day mengikuti
   * isi dump.
   */
  void restoreFrom(InputStream sql);

  /**
   * Tulis dump auto ke path file di server (dipakai sebelum SOD/EOD).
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

  /** Metadata ringkas satu file auto-backup. */
  record AutoBackupEntry(String filename, long sizeBytes, long lastModifiedEpochMs) {}
}
