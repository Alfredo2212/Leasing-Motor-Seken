package com.motokredit.kehadiran.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.kehadiran.domain.AbsensiRecord;
import com.motokredit.kehadiran.domain.KehadiranPoint;
import com.motokredit.kehadiran.service.KehadiranCompliance.Color;
import com.motokredit.kehadiran.service.KehadiranCompliance.Result;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import org.junit.jupiter.api.Test;

class KehadiranComplianceTest {

  @Test
  void hijauJikaMasukDanPulangSesuaiJamTitik() {
    KehadiranPoint p = point("001", LocalTime.of(8, 0), LocalTime.of(17, 0));
    AbsensiRecord r = new AbsensiRecord(1L, LocalDate.of(2026, 11, 18));
    r.setMasukAt(instantWib(2026, 11, 18, 7, 55));
    r.setPulangAt(instantWib(2026, 11, 18, 17, 10));
    r.setKodeCabangMasuk("001");
    r.setKodeCabangPulang("001");

    Result result =
        KehadiranCompliance.evaluate(r, r.getTanggal(), false, false, Map.of("001", p));
    assertEquals(Color.GREEN, result.color());
    assertEquals("OK", result.keteranganText());
  }

  @Test
  void merahTanpaAppealJikaTerlambat() {
    KehadiranPoint p = point("001", LocalTime.of(8, 0), LocalTime.of(17, 0));
    AbsensiRecord r = new AbsensiRecord(1L, LocalDate.of(2026, 11, 18));
    r.setMasukAt(instantWib(2026, 11, 18, 8, 30));
    r.setPulangAt(instantWib(2026, 11, 18, 17, 0));
    r.setKodeCabangMasuk("001");
    r.setKodeCabangPulang("001");

    Result result =
        KehadiranCompliance.evaluate(r, r.getTanggal(), false, false, Map.of("001", p));
    assertEquals(Color.RED, result.color());
    assertEquals("BERMASALAH", result.keteranganText());
  }

  @Test
  void kuningJikaAdaAppeal() {
    KehadiranPoint p = point("001", LocalTime.of(8, 0), LocalTime.of(17, 0));
    AbsensiRecord r = new AbsensiRecord(1L, LocalDate.of(2026, 11, 18));
    r.setMasukAt(instantWib(2026, 11, 18, 8, 30));
    r.setPulangAt(instantWib(2026, 11, 18, 17, 0));
    r.setKodeCabangMasuk("001");
    r.setKodeCabangPulang("001");
    r.setAppealText("Macet di jalan");

    Result result =
        KehadiranCompliance.evaluate(r, r.getTanggal(), false, false, Map.of("001", p));
    assertEquals(Color.YELLOW, result.color());
    assertEquals("Macet di jalan", result.keteranganText());
  }

  @Test
  void skipWarnaHariIniDanLibur() {
    Result today =
        KehadiranCompliance.evaluate(
            null, LocalDate.now(KehadiranCompliance.ZONE_WIB), false, true, Map.of());
    assertEquals(Color.NONE, today.color());
    Result libur =
        KehadiranCompliance.evaluate(null, LocalDate.of(2026, 11, 18), true, false, Map.of());
    assertEquals(Color.NONE, libur.color());
  }

  @Test
  void formatJamTanpaRecord() {
    assertTrue(KehadiranCompliance.formatJam(null).contains("-"));
  }

  private static KehadiranPoint point(String kode, LocalTime masuk, LocalTime pulang) {
    KehadiranPoint p = new KehadiranPoint(kode);
    p.setJamMasuk(masuk);
    p.setJamPulang(pulang);
    p.setLat(-6.2);
    p.setLng(106.8);
    p.setRadiusM(100);
    return p;
  }

  private static Instant instantWib(int y, int m, int d, int h, int min) {
    return LocalDate.of(y, m, d)
        .atTime(h, min)
        .atZone(KehadiranCompliance.ZONE_WIB)
        .toInstant();
  }
}
