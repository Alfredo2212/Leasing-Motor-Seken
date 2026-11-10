package com.motokredit.backup.service;

import com.motokredit.license.LicensePhase;
import com.motokredit.license.service.LicenseService;
import org.springframework.stereotype.Component;

/**
 * Gate akses fitur Backup & Restore.
 *
 * <p>Hanya fase lisensi {@link LicensePhase#UNLOCKED} yang diizinkan. Trial / LOCKED / PRE_TRIAL
 * menolak (termasuk skip auto-backup).
 */
@Component
public class BackupFeatureGate {

  private final LicenseService licenseService;

  public BackupFeatureGate(LicenseService licenseService) {
    this.licenseService = licenseService;
  }

  /**
   * @return {@code true} hanya jika status lisensi saat ini {@link LicensePhase#UNLOCKED}
   */
  public boolean isBackupFeatureAllowed() {
    return licenseService.status().state() == LicensePhase.UNLOCKED;
  }
}
