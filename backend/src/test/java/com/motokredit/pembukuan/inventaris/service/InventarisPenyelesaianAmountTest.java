package com.motokredit.pembukuan.inventaris.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.motokredit.common.web.ApiException;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Unit tests for Pair 2 settlement amount (mid-life catch-up vs after final JTO residual Rp1). */
class InventarisPenyelesaianAmountTest {

  private static final LocalDate JTO_AKHIR = LocalDate.of(2026, 6, 30);

  @Test
  void midLife_catchUpIncludesResidualSoLifeTotalEqualsNominal() {
    BigDecimal nominal = new BigDecimal("100000.00");
    BigDecimal posted = new BigDecimal("40000.00"); // schedule sum so far (no residual yet)
    BigDecimal pair2 =
        TransaksiInventarisService.resolvePair2SettleAmount(
            LocalDate.of(2026, 3, 15), JTO_AKHIR, nominal, posted);
    assertEquals(0, new BigDecimal("60000.00").compareTo(pair2));
    assertEquals(0, nominal.compareTo(posted.add(pair2)));
  }

  @Test
  void onFinalJto_catchUpEqualsNominalMinusPosted() {
    BigDecimal nominal = new BigDecimal("100000.00");
    BigDecimal posted = new BigDecimal("99999.00"); // all schedule rows posted
    BigDecimal pair2 =
        TransaksiInventarisService.resolvePair2SettleAmount(
            JTO_AKHIR, JTO_AKHIR, nominal, posted);
    assertEquals(0, BigDecimal.ONE.compareTo(pair2));
  }

  @Test
  void afterFinalJto_pair2IsOneRupiah() {
    BigDecimal nominal = new BigDecimal("100000.00");
    BigDecimal posted = new BigDecimal("99999.00");
    BigDecimal pair2 =
        TransaksiInventarisService.resolvePair2SettleAmount(
            LocalDate.of(2026, 7, 1), JTO_AKHIR, nominal, posted);
    assertEquals(0, BigDecimal.ONE.compareTo(pair2));
  }

  @Test
  void postedExceedsNominal_rejected() {
    assertThrows(
        ApiException.class,
        () ->
            TransaksiInventarisService.resolvePair2SettleAmount(
                LocalDate.of(2026, 3, 1),
                JTO_AKHIR,
                new BigDecimal("100.00"),
                new BigDecimal("101.00")));
  }
}
