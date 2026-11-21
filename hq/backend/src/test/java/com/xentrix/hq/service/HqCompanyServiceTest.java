package com.xentrix.hq.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class HqCompanyServiceTest {

  @Test
  void normalizeNama_rejectsBlank() {
    ResponseStatusException ex =
        assertThrows(ResponseStatusException.class, () -> HqCompanyService.normalizeNama("  "));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    assertEquals("Nama perusahaan wajib diisi.", ex.getReason());
  }

  @Test
  void normalizeNama_trims() {
    assertEquals("PT Contoh", HqCompanyService.normalizeNama("  PT Contoh  "));
  }

  @Test
  void normalizeNotes_blankBecomesNull() {
    assertNull(HqCompanyService.normalizeNotes("   "));
  }

  @Test
  void normalizeNotes_rejectsTooLong() {
    String longNotes = "x".repeat(1001);
    ResponseStatusException ex =
        assertThrows(ResponseStatusException.class, () -> HqCompanyService.normalizeNotes(longNotes));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
  }
}
