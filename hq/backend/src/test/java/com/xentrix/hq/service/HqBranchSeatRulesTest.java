package com.xentrix.hq.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.xentrix.hq.service.HqBranchSeatRules.SeatOption;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class HqBranchSeatRulesTest {

  @Test
  void initialOnlySeat002Red() {
    List<SeatOption> options = HqBranchSeatRules.buildOptions(List.of());
    assertEquals(1, options.size());
    assertEquals(2, options.get(0).seat());
    assertEquals("002", options.get(0).kodeCabang());
    assertFalse(options.get(0).issued());
  }

  @Test
  void after002_showsGreenAndNextRed() {
    List<SeatOption> options = HqBranchSeatRules.buildOptions(List.of(2));
    assertEquals(2, options.size());
    assertTrue(options.get(0).issued());
    assertEquals(3, options.get(1).seat());
    assertFalse(options.get(1).issued());
  }

  @Test
  void after003_shows004Red() {
    List<SeatOption> options = HqBranchSeatRules.buildOptions(List.of(2, 3));
    assertEquals(3, options.size());
    assertEquals(4, options.get(2).seat());
    assertFalse(options.get(2).issued());
  }

  @Test
  void regenerateGreenAllowed() {
    HqBranchSeatRules.assertSeatAllowed(2, List.of(2, 3));
  }

  @Test
  void cannotSkipSeat() {
    assertThrows(
        ResponseStatusException.class,
        () -> HqBranchSeatRules.assertSeatAllowed(4, List.of(2)));
  }
}
