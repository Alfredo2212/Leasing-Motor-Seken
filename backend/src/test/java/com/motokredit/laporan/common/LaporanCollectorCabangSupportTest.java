package com.motokredit.laporan.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.access.service.LaporanScopeService;
import java.util.Set;
import java.util.List;
import org.junit.jupiter.api.Test;

class LaporanCollectorCabangSupportTest {

  @Test
  void cifLolosJikaPunyaKontrakDiCabangFilter() {
    Set<String> cabangs = Set.of("001", "002");
    assertTrue(
        LaporanCollectorCabangSupport.cifMatchesFilter(
            "CIF1", "002", List.of("001", "002"), cabangs));
    assertFalse(
        LaporanCollectorCabangSupport.cifMatchesFilter(
            "CIF1", "003", List.of("001", "002"), cabangs));
  }

  @Test
  void listCabangGabungUrutNaik() {
    assertEquals(
        "001, 002",
        LaporanCollectorCabangSupport.listCabangForCif(
            Set.of("002", "001", "003"), List.of("001", "002")));
  }

  @Test
  void tanpaKontrakTidakLolos() {
    assertFalse(
        LaporanCollectorCabangSupport.cifMatchesFilter(
            "CIF-X", "001", List.of("001"), Set.of()));
  }

  @Test
  void mode000ButuhKontrakDiScope() {
    assertTrue(
        LaporanCollectorCabangSupport.cifMatchesFilter(
            "CIF1",
            LaporanScopeService.KODE_KONSOL,
            List.of("001", "002"),
            Set.of("002")));
  }
}