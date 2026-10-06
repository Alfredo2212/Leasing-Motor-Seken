package com.motokredit.laporan.inventaris.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.motokredit.laporan.inventaris.service.LaporanInventarisService.Progress;
import com.motokredit.pembukuan.amor.AmorLineStatuses;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventarisAmorLine;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Progress list/jadwal: bulanKe & sudahDiamor dari baris POSTED tersimpan (bukan recompute). */
class LaporanInventarisProgressTest {

  @Test
  void fromStoredLines_countsOnlyPostedAndComputesSisa() {
    BigDecimal nominal = new BigDecimal("1200000.00");
    List<TransaksiInventarisAmorLine> lines =
        List.of(
            line(1, LocalDate.of(2026, 1, 31), "400000.00", AmorLineStatuses.POSTED),
            line(2, LocalDate.of(2026, 2, 28), "400000.00", AmorLineStatuses.POSTED),
            line(3, LocalDate.of(2026, 3, 31), "400000.00", AmorLineStatuses.PENDING));

    Progress p = Progress.fromStoredLines(nominal, lines);

    assertEquals(LocalDate.of(2026, 1, 31), p.jtoAwal());
    assertEquals(LocalDate.of(2026, 3, 31), p.jtoAkhir());
    assertEquals(2, p.bulanKe());
    assertEquals(0, new BigDecimal("800000.00").compareTo(p.sudahDiamor()));
    assertEquals(0, new BigDecimal("400000.00").compareTo(p.sisa()));
  }

  @Test
  void fromStoredLines_emptyOrNull_returnsFullSisa() {
    BigDecimal nominal = new BigDecimal("500000.00");

    Progress empty = Progress.fromStoredLines(nominal, List.of());
    assertNull(empty.jtoAwal());
    assertNull(empty.jtoAkhir());
    assertEquals(0, empty.bulanKe());
    assertEquals(0, BigDecimal.ZERO.compareTo(empty.sudahDiamor()));
    assertEquals(0, nominal.compareTo(empty.sisa()));

    Progress nullLines = Progress.fromStoredLines(nominal, null);
    assertEquals(0, nullLines.bulanKe());
    assertEquals(0, nominal.compareTo(nullLines.sisa()));
  }

  @Test
  void amorMulaiLabel_indonesian() {
    assertEquals("Akhir bulan ini", LaporanInventarisService.amorMulaiLabel("AKHIR_BULAN_INI"));
    assertEquals(
        "Akhir bulan berikutnya",
        LaporanInventarisService.amorMulaiLabel("AKHIR_BULAN_BERIKUTNYA"));
  }

  private static TransaksiInventarisAmorLine line(
      int noBulan, LocalDate jt, String nominal, String status) {
    TransaksiInventarisAmorLine l = new TransaksiInventarisAmorLine();
    l.setNoBulan(noBulan);
    l.setTglJatuhTempo(jt);
    l.setNominal(new BigDecimal(nominal));
    l.setStatus(status);
    return l;
  }
}
