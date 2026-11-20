package com.motokredit.license.web.dto;

import com.motokredit.license.LicensePhase;

public record LicenseStatusResponse(
    LicensePhase state,
    boolean trialDisplay,
    boolean loginBlocked,
    String requestCode,
    /** True jika entitlement EDGE aktif (edge_unlocked_at terisi + MID cocok). */
    boolean edgeLicensed,
    /** True jika sudah ada ≥1 slot cabang tambahan (hasil redeem BRANCH). */
    boolean branchLicensed,
    /** Jumlah baris Master Cabang (termasuk 001). */
    int branchSlotCount,
    /** Seat BRANCH berikutnya yang boleh di-redeem (≥ 2). */
    int nextBranchSeat) {

  /** Factory singkat untuk tes / stub (slot pusat saja, next seat = 2). */
  public static LicenseStatusResponse of(
      LicensePhase state, String requestCode, boolean edgeLicensed) {
    return of(state, requestCode, edgeLicensed, false, 1, 2);
  }

  public static LicenseStatusResponse of(
      LicensePhase state,
      String requestCode,
      boolean edgeLicensed,
      boolean branchLicensed,
      int branchSlotCount,
      int nextBranchSeat) {
    return new LicenseStatusResponse(
        state,
        state == LicensePhase.TRIAL || state == LicensePhase.LOCKED,
        state == LicensePhase.LOCKED,
        requestCode,
        edgeLicensed,
        branchLicensed,
        branchSlotCount,
        nextBranchSeat);
  }
}
