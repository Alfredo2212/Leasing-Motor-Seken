package com.motokredit.denah.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.motokredit.common.web.ApiException;
import com.motokredit.kehadiran.domain.KehadiranPoint;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/** PHASE 16.2 — Denah Origin = Kehadiran terdekat (Cabang §8; EDGE §3.5). */
class DenahOriginNearestTest {

  @Test
  void duaTitikPilihNearest() {
    KehadiranPoint p001 = point("001", -6.200000, 106.800000);
    KehadiranPoint p002 = point("002", -6.210000, 106.810000);
    KehadiranPoint chosen =
        DenahLokasiService.nearestOrigin(List.of(p001, p002), -6.209500, 106.809500);
    assertEquals("002", chosen.getKodeCabang());
  }

  @Test
  void jarakSamaTieBreakKodeKecil() {
    KehadiranPoint p002 = point("002", -6.200000, 106.800000);
    KehadiranPoint p001 = point("001", -6.200000, 106.800000);
    KehadiranPoint chosen =
        DenahLokasiService.nearestOrigin(List.of(p002, p001), -6.200000, 106.800000);
    assertEquals("001", chosen.getKodeCabang());
  }

  @Test
  void tanpaTitikDitolak() {
    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> DenahLokasiService.nearestOrigin(List.of(), -6.2, 106.8));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertEquals(DenahLokasiService.MSG_ORIGIN, ex.getMessage());
  }

  @Test
  void skipTanpaKoordinat() {
    KehadiranPoint kosong = new KehadiranPoint("001");
    kosong.setAktif(true);
    KehadiranPoint p002 = point("002", -6.210000, 106.810000);
    KehadiranPoint chosen =
        DenahLokasiService.nearestOrigin(List.of(kosong, p002), -6.210000, 106.810000);
    assertEquals("002", chosen.getKodeCabang());
  }

  private static KehadiranPoint point(String kode, double lat, double lng) {
    KehadiranPoint p = new KehadiranPoint(kode);
    p.setLat(lat);
    p.setLng(lng);
    p.setAktif(true);
    return p;
  }
}
