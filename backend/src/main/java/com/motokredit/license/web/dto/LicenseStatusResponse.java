package com.motokredit.license.web.dto;

import com.motokredit.license.LicensePhase;

public record LicenseStatusResponse(LicensePhase state, boolean trialDisplay, boolean loginBlocked) {

  public static LicenseStatusResponse of(LicensePhase state) {
    return new LicenseStatusResponse(
        state,
        state == LicensePhase.TRIAL || state == LicensePhase.LOCKED,
        state == LicensePhase.LOCKED);
  }
}
