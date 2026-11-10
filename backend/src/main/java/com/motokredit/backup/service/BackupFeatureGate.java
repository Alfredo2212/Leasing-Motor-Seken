package com.motokredit.backup.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.license.LicensePhase;
import com.motokredit.license.service.LicenseService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Gate akses fitur Backup & Restore.
 *
 * <p>Hanya fase lisensi {@link LicensePhase#UNLOCKED} yang diizinkan. Trial / LOCKED / PRE_TRIAL
 * menolak (termasuk skip auto-backup).
 */
@Component
public class BackupFeatureGate {

  /** Pesan UI/API yang sama dengan placeholder trial di menu Backup & Restore. */
  public static final String BLOCKED_MESSAGE = "Tidak dapat digunakan dalam mode trial";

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

  /**
   * Tolak dengan HTTP 403 bila lisensi bukan {@link LicensePhase#UNLOCKED}.
   *
   * <p>Pesan diseragamkan dengan perilaku trial di frontend (termasuk LOCKED / PRE_TRIAL).
   */
  public void requireBackupFeatureAllowed() {
    if (!isBackupFeatureAllowed()) {
      throw new ApiException(HttpStatus.FORBIDDEN, BLOCKED_MESSAGE);
    }
  }
}
