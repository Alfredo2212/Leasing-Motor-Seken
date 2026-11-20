package com.motokredit.collector.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.motokredit.collector.web.dto.CollectorKolFlagsDto;
import com.motokredit.collector.web.dto.UpdateCollectorSettingsRequest;
import com.motokredit.common.web.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class CollectorSettingsValidatorTest {

  @Test
  void defaultSpekLolos() {
    assertDoesNotThrow(() -> CollectorSettingsValidator.validate(valid()));
  }

  @Test
  void poolTanpaKolDitolak() {
    UpdateCollectorSettingsRequest request =
        new UpdateCollectorSettingsRequest(
            1,
            new CollectorKolFlagsDto(false, false, false, false, false),
            true,
            1,
            dpkToM(),
            true,
            80,
            10);
    ApiException ex =
        assertThrows(ApiException.class, () -> CollectorSettingsValidator.validate(request));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertEquals(CollectorSettingsValidator.MSG_POOL_KOL, ex.getMessage());
  }

  @Test
  void setoranOnTanpaKolDitolak() {
    UpdateCollectorSettingsRequest request =
        new UpdateCollectorSettingsRequest(
            1,
            dpkToM(),
            true,
            1,
            new CollectorKolFlagsDto(false, false, false, false, false),
            true,
            80,
            10);
    ApiException ex =
        assertThrows(ApiException.class, () -> CollectorSettingsValidator.validate(request));
    assertEquals(CollectorSettingsValidator.MSG_SETORAN_KOL, ex.getMessage());
  }

  @Test
  void setoranOffBolehTanpaKol() {
    UpdateCollectorSettingsRequest request =
        new UpdateCollectorSettingsRequest(
            1,
            dpkToM(),
            false,
            1,
            new CollectorKolFlagsDto(false, false, false, false, false),
            true,
            80,
            10);
    assertDoesNotThrow(() -> CollectorSettingsValidator.validate(request));
  }

  private static UpdateCollectorSettingsRequest valid() {
    return new UpdateCollectorSettingsRequest(1, dpkToM(), true, 1, dpkToM(), true, 80, 10);
  }

  private static CollectorKolFlagsDto dpkToM() {
    return new CollectorKolFlagsDto(false, true, true, true, true);
  }
}
