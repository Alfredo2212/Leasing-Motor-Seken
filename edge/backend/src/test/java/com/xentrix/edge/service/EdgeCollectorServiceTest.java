package com.xentrix.edge.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class EdgeCollectorServiceTest {

  @Test
  void koordinatNolDiabaikan() {
    assertFalse(EdgeCollectorService.validCoord(0d, 0d));
    assertTrue(EdgeCollectorService.validCoord(-6.2, 106.8));
  }

  @Test
  void jenisKosongDitolak() {
    assertThrows(ResponseStatusException.class, () -> EdgeCollectorService.normalizeJenis(""));
    assertThrows(ResponseStatusException.class, () -> EdgeCollectorService.normalizeJenis("SURAT"));
  }
}
