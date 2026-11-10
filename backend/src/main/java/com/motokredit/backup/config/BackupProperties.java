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
}
