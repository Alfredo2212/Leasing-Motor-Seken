package com.motokredit.auth.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LicenseLockFilterTest {

  @Test
  void allowListStaysOnPublicLicenseBrandingLogoutAndHealth() {
    assertTrue(LicenseLockFilter.isAllowedWhileLocked("/api/public/license/status"));
    assertTrue(LicenseLockFilter.isAllowedWhileLocked("/api/public/license/unlock"));
    assertTrue(LicenseLockFilter.isAllowedWhileLocked("/api/public/branding"));
    assertTrue(LicenseLockFilter.isAllowedWhileLocked("/api/public/branding/logo"));
    assertTrue(LicenseLockFilter.isAllowedWhileLocked("/api/public/version"));
    assertTrue(LicenseLockFilter.isAllowedWhileLocked("/api/auth/logout"));
    assertTrue(LicenseLockFilter.isAllowedWhileLocked("/actuator/health"));
  }

  @Test
  void parentSegmentsCannotSkipTheLock() {
    assertFalse(LicenseLockFilter.isAllowedWhileLocked("/api/public/license/../me"));
    assertFalse(LicenseLockFilter.isAllowedWhileLocked("/api/public/branding/%2e%2e/me"));
    assertFalse(LicenseLockFilter.isAllowedWhileLocked("/api/public/license/%2E%2E/auth/login"));
    assertFalse(LicenseLockFilter.isAllowedWhileLocked("/api/auth/login"));
    assertFalse(LicenseLockFilter.isAllowedWhileLocked("/api/eod/sod"));
    assertFalse(LicenseLockFilter.isAllowedWhileLocked(null));
  }
}
