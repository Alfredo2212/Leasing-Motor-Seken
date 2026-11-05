package com.motokredit.license.web.dto;

import com.motokredit.license.LicensePhase;

public record LicenseStatusResponse(
    LicensePhase state, boolean trialDisplay, boolean loginBlocked, String requestCode) {

  public static LicenseStatusResponse of(LicensePhase state, String requestCode) {
    return new LicenseStatusResponse(
        state,
        state == LicensePhase.TRIAL || state == LicensePhase.LOCKED,
        state == LicensePhase.LOCKED,
        requestCode);
  }
}
