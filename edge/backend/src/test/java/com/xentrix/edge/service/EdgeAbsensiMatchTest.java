package com.xentrix.edge.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.xentrix.edge.domain.EdgeKehadiranPoint;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

/**
 * PHASE 16.1 — any-office match: radius → nearest; tie-break kode lebih kecil (EDGE §2.14 / Cabang
 * §7).
 */
class EdgeAbsensiMatchTest {

  @Test
  void matchTitik002MeskiHome001() {
    EdgeKehadiranPoint p001 = point("001", -6.200000, 106.800000, 100);
    EdgeKehadiranPoint p002 = point("002", -6.210000, 106.810000, 100);
    EdgeAbsensiService.Match match =
        EdgeAbsensiService.matchPoint(List.of(p001, p002), -6.210050, 106.810050);
    assertEquals("002", match.kodeCabang());
  }

  @Test
  void overlapPilihNearest() {
    EdgeKehadiranPoint p001 = point("001", -6.200000, 106.800000, 500);
    EdgeKehadiranPoint p002 = point("002", -6.200200, 106.800200, 500);
    EdgeAbsensiService.Match match =
        EdgeAbsensiService.matchPoint(List.of(p001, p002), -6.200010, 106.800010);
    assertEquals("001", match.kodeCabang());
  }

  @Test
  void jarakSamaTieBreakKodeKecil() {
    EdgeKehadiranPoint p002 = point("002", -6.200000, 106.800000, 100);
    EdgeKehadiranPoint p001 = point("001", -6.200000, 106.800000, 100);
    EdgeAbsensiService.Match match =
        EdgeAbsensiService.matchPoint(List.of(p002, p001), -6.200000, 106.800000);
    assertEquals("001", match.kodeCabang());
  }

  @Test
  void diLuarSemuaRadiusDitolak() {
    EdgeKehadiranPoint p001 = point("001", -6.200000, 106.800000, 50);
    assertThrows(
        ResponseStatusException.class,
        () -> EdgeAbsensiService.matchPoint(List.of(p001), -6.300000, 106.900000));
  }

  private static EdgeKehadiranPoint point(String kode, double lat, double lng, int radius) {
    EdgeKehadiranPoint p = new EdgeKehadiranPoint();
    p.setKodeCabang(kode);
    p.setLat(lat);
    p.setLng(lng);
    p.setRadiusM(radius);
    return p;
  }
}
