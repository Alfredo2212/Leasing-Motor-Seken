package com.motokredit.backup.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.motokredit.common.web.ApiException;
import com.motokredit.license.LicensePhase;
import com.motokredit.license.service.LicenseService;
import com.motokredit.license.web.dto.LicenseStatusResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.HttpStatus;

class BackupFeatureGateTest {

  private LicenseService licenseService;
  private BackupFeatureGate gate;

  @BeforeEach
  void setUp() {
    licenseService = mock(LicenseService.class);
    gate = new BackupFeatureGate(licenseService);
  }

  @Test
  void allowedOnlyWhenUnlocked() {
    when(licenseService.status())
        .thenReturn(
            LicenseStatusResponse.of(
                LicensePhase.UNLOCKED, "ABCDE-FGHIJ-KLMNO-PQRST-UVWXY", false));

    assertTrue(gate.isBackupFeatureAllowed());
    assertDoesNotThrow(gate::requireBackupFeatureAllowed);
  }

  @ParameterizedTest
  @EnumSource(
      value = LicensePhase.class,
      names = {"PRE_TRIAL", "TRIAL", "LOCKED"})
  void blockedOutsideUnlocked(LicensePhase phase) {
    when(licenseService.status())
        .thenReturn(LicenseStatusResponse.of(phase, "ABCDE-FGHIJ-KLMNO-PQRST-UVWXY", false));

    assertFalse(gate.isBackupFeatureAllowed());
    ApiException ex = assertThrows(ApiException.class, gate::requireBackupFeatureAllowed);
    assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    assertEquals(BackupFeatureGate.BLOCKED_MESSAGE, ex.getMessage());
  }
}
