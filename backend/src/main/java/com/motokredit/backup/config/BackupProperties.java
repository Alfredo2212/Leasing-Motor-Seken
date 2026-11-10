package com.motokredit.backup.config;

import com.motokredit.backup.BackupConstants;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Konfigurasi penyimpanan auto-backup SQL di server.
 *
 * <p>Download manual lewat browser tidak memakai slot retensi auto.
 */
@ConfigurationProperties(prefix = "app.backup")
public class BackupProperties {

  /** Direktori auto SQL backup (SOD/EOD). Default {@link BackupConstants#DEFAULT_AUTO_DIR}. */
  private String autoDir = BackupConstants.DEFAULT_AUTO_DIR;

  /** Maksimum file auto terbaru yang disimpan. Default {@link BackupConstants#AUTO_RETENTION_MAX}. */
  private int retentionMax = BackupConstants.AUTO_RETENTION_MAX;

  /**
   * Perintah {@code pg_dump} (PATH atau path absolut). Default {@code pg_dump}. Digunakan engine
   * dump Phase 2.
   */
  private String pgDumpCommand = "pg_dump";

  /**
   * Perintah {@code psql} (PATH atau path absolut). Default {@code psql}. Digunakan engine restore
   * Phase 3.
   */
  private String psqlCommand = "psql";

  public String getAutoDir() {
    return autoDir;
  }

  public void setAutoDir(String autoDir) {
    this.autoDir = autoDir;
  }

  public int getRetentionMax() {
    return retentionMax;
  }

  public void setRetentionMax(int retentionMax) {
    this.retentionMax = retentionMax;
  }

  public String getPgDumpCommand() {
    return pgDumpCommand;
  }

  public void setPgDumpCommand(String pgDumpCommand) {
    this.pgDumpCommand = pgDumpCommand;
  }

  public String getPsqlCommand() {
    return psqlCommand;
  }

  public void setPsqlCommand(String psqlCommand) {
    this.psqlCommand = psqlCommand;
  }
}
