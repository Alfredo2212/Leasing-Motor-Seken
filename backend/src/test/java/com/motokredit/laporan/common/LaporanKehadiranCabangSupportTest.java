package com.motokredit.laporan.common;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.kehadiran.domain.AbsensiRecord;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class LaporanKehadiranCabangSupportTest {

  @Test
  void concrete002HanyaTitik002() {
    AbsensiRecord r = new AbsensiRecord(1L, LocalDate.of(2026, 1, 1));
    r.setKodeCabangMasuk("001");
    r.setKodeCabangPulang("001");
    assertFalse(
        LaporanKehadiranCabangSupport.matchesTitikAbsen(r, "002", List.of("001", "002")));
    r.setKodeCabangMasuk("002");
    assertTrue(LaporanKehadiranCabangSupport.matchesTitikAbsen(r, "002", List.of("001", "002")));
  }

  @Test
  void tanpaAbsenTidakMasukFilterKonkret() {
    assertFalse(
        LaporanKehadiranCabangSupport.matchesTitikAbsen(null, "002", List.of("001", "002")));
  }

  @Test
  void tanpaAbsenMasukMode000() {
    assertTrue(
        LaporanKehadiranCabangSupport.matchesTitikAbsen(
            null, LaporanScopeService.KODE_KONSOL, List.of("001", "002")));
  }
}