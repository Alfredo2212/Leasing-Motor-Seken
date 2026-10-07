package com.motokredit.pembukuan.amor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class AmorFlatScheduleGeneratorTest {

  @Test
  void residualLastMonth_100000_div_3_bddFullNominal() {
    List<AmorScheduleLine> rows =
        AmorFlatScheduleGenerator.generate(
            new BigDecimal("100000"),
            3,
            AmorMulaiMode.AKHIR_BULAN_INI,
            LocalDate.of(2026, 1, 15));

    assertEquals(3, rows.size());
    assertEquals(new BigDecimal("33333"), rows.get(0).nominal());
    assertEquals(new BigDecimal("33333"), rows.get(1).nominal());
    assertEquals(new BigDecimal("33334"), rows.get(2).nominal());
    assertEquals(0, AmorFlatScheduleGenerator.sumNominal(rows).compareTo(new BigDecimal("100000")));
  }

  @Test
  void inventaris_leaveResidualOne_100000_div_3() {
    List<AmorScheduleLine> rows =
        AmorFlatScheduleGenerator.generate(
            new BigDecimal("100000"),
            3,
            AmorMulaiMode.AKHIR_BULAN_INI,
            LocalDate.of(2026, 1, 15),
            true);

    assertEquals(3, rows.size());
    assertEquals(new BigDecimal("33333"), rows.get(0).nominal());
    assertEquals(new BigDecimal("33333"), rows.get(1).nominal());
    assertEquals(new BigDecimal("33333"), rows.get(2).nominal());
    assertEquals(0, AmorFlatScheduleGenerator.sumNominal(rows).compareTo(new BigDecimal("99999")));
  }

  @Test
  void inventaris_leaveResidualOne_rejectsNominalOneOrLess() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            AmorFlatScheduleGenerator.generate(
                BigDecimal.ONE,
                3,
                AmorMulaiMode.AKHIR_BULAN_INI,
                LocalDate.of(2026, 1, 15),
                true));
  }

  @Test
  void akhirBulanIni_midMonth_firstJtIsMonthEnd() {
    List<AmorScheduleLine> rows =
        AmorFlatScheduleGenerator.generate(
            new BigDecimal("90000"),
            2,
            AmorMulaiMode.AKHIR_BULAN_INI,
            LocalDate.of(2026, 1, 15));

    assertEquals(LocalDate.of(2026, 1, 31), rows.get(0).tglJatuhTempo());
    assertEquals(LocalDate.of(2026, 2, 28), rows.get(1).tglJatuhTempo());
  }

  @Test
  void akhirBulanIni_whenTodayIsMonthEnd_stillSameMonthEnd() {
    LocalDate monthEnd = LocalDate.of(2026, 1, 31);
    List<AmorScheduleLine> rows =
        AmorFlatScheduleGenerator.generate(
            new BigDecimal("50000"), 1, AmorMulaiMode.AKHIR_BULAN_INI, monthEnd);

    assertEquals(1, rows.size());
    assertEquals(monthEnd, rows.get(0).tglJatuhTempo());
    assertEquals(0, rows.get(0).nominal().compareTo(new BigDecimal("50000")));
  }

  @Test
  void akhirBulanBerikutnya_fromMonthEnd() {
    List<AmorScheduleLine> rows =
        AmorFlatScheduleGenerator.generate(
            new BigDecimal("100000"),
            3,
            AmorMulaiMode.AKHIR_BULAN_BERIKUTNYA,
            LocalDate.of(2026, 1, 31));

    assertEquals(LocalDate.of(2026, 2, 28), rows.get(0).tglJatuhTempo());
    assertEquals(LocalDate.of(2026, 3, 31), rows.get(1).tglJatuhTempo());
    assertEquals(LocalDate.of(2026, 4, 30), rows.get(2).tglJatuhTempo());
    assertTrue(rows.stream().allMatch(r -> r.tglJatuhTempo().getDayOfMonth()
        == r.tglJatuhTempo().lengthOfMonth()));
  }

  @Test
  void allJtAreLastDayOfMonth_acrossLeapFeb() {
    List<AmorScheduleLine> rows =
        AmorFlatScheduleGenerator.generate(
            new BigDecimal("120000"),
            3,
            AmorMulaiMode.AKHIR_BULAN_INI,
            LocalDate.of(2024, 1, 10));

    assertEquals(LocalDate.of(2024, 1, 31), rows.get(0).tglJatuhTempo());
    assertEquals(LocalDate.of(2024, 2, 29), rows.get(1).tglJatuhTempo());
    assertEquals(LocalDate.of(2024, 3, 31), rows.get(2).tglJatuhTempo());
  }
}
