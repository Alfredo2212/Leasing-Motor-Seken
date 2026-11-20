package com.motokredit.license.web.dto;

import com.motokredit.license.LicensePhase;

public record LicenseStatusResponse(
    LicensePhase state,
    boolean trialDisplay,
    boolean loginBlocked,
    String requestCode,
    /** True jika entitlement EDGE aktif (edge_unlocked_at terisi + MID cocok). */
    boolean edgeLicensed,
    /** Stub: redeem BRANCH belum diimplementasi penuh. */
    boolean branchLicensed) {

  public static LicenseStatusResponse of(
      LicensePhase state, String requestCode, boolean edgeLicensed) {
    return new LicenseStatusResponse(
        state,
        state == LicensePhase.TRIAL || state == LicensePhase.LOCKED,
        state == LicensePhase.LOCKED,
        requestCode,
        edgeLicensed,
        false);
  }
}
