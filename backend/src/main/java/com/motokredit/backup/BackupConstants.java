package com.motokredit.backup;

/**
 * Konstanta fitur Backup & Restore (dump/restore SQL, auto-backup, zip uploads).
 */
public final class BackupConstants {

  /** Teks konfirmasi wajib diketik persis saat restore (checkbox + ketik token). */
  public static final String RESTORE_CONFIRM_TOKEN = "RESTORE";

  /** Prefiks nama file auto-backup sebelum Start of Day. */
  public static final String AUTO_SOD_PREFIX = "backup-sod-";

  /** Prefiks nama file auto-backup sebelum End of Day (termasuk cascade libur). */
  public static final String AUTO_EOD_PREFIX = "backup-eod-";

  /** Jumlah maksimum file auto-backup yang dipertahankan (terbaru). */
  public static final int AUTO_RETENTION_MAX = 100;

  /** Direktori default penyimpanan auto SQL backup di server. */
  public static final String DEFAULT_AUTO_DIR = "./data/backups/auto";

  /** Ekstensi dump PostgreSQL penuh. */
  public static final String SQL_EXTENSION = ".sql";

  /** Prefiks nama file unduhan backup database (sql) manual. */
  public static final String DATABASE_SQL_PREFIX = "xentrix-database-";

  /** Prefiks nama file unduhan backup uploads (zip). */
  public static final String UPLOADS_ZIP_PREFIX = "xentrix-uploads-";

  /** Ekstensi arsip uploads. */
  public static final String ZIP_EXTENSION = ".zip";

  /** Nama entri root di dalam zip uploads (bukan path absolut di disk). */
  public static final String UPLOAD_ZIP_ROOT_NASABAH = "nasabah";

  public static final String UPLOAD_ZIP_ROOT_AGUNAN = "agunan";

  public static final String UPLOAD_ZIP_ROOT_AVATAR = "avatar";

  public static final String UPLOAD_ZIP_ROOT_COMPANY = "company";

  private BackupConstants() {}
}
