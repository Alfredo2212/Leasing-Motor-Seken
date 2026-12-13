package com.motokredit.accounting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.accounting.service.RakNeracaDisplayHelper;
import com.motokredit.accounting.service.RakNeracaDisplayHelper.NoMinusResult;
import com.motokredit.accounting.service.RakNeracaDisplayHelper.RakDisplayResult;
import com.motokredit.accounting.service.RakNeracaDisplayHelper.RakDisplayRow;
import com.motokredit.master.coa.domain.ChartOfAccount;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class RakNeracaDisplayHelperTest {

  @Test
  void noMinusSatuSisiTerisiSesuaiSpek41() {
    NoMinusResult r =
        RakNeracaDisplayHelper.noMinus(new BigDecimal("500001"), new BigDecimal("500000"));
    assertEquals(0, r.aktiva().compareTo(BigDecimal.ONE));
    assertEquals(0, r.passiva().compareTo(BigDecimal.ZERO));

    NoMinusResult r2 =
        RakNeracaDisplayHelper.noMinus(new BigDecimal("100"), new BigDecimal("400"));
    assertEquals(0, r2.aktiva().compareTo(BigDecimal.ZERO));
    assertEquals(0, r2.passiva().compareTo(new BigDecimal("300")));

    NoMinusResult r3 =
        RakNeracaDisplayHelper.noMinus(new BigDecimal("50"), new BigDecimal("50"));
    assertEquals(0, r3.aktiva().compareTo(BigDecimal.ZERO));
    assertEquals(0, r3.passiva().compareTo(BigDecimal.ZERO));
  }

  @Test
  void sliceMenampilkanRakMilikSendiriDanNoMinus() {
    ChartOfAccount ownA = leaf(1L, "109901", true, "001");
    ChartOfAccount ownP = leaf(2L, "209901", true, "001");
    ChartOfAccount cab2A = leaf(3L, "109902", true, "002");
    ChartOfAccount cab2P = leaf(4L, "209902", true, "002");
    ChartOfAccount kas = leaf(5L, "110001", false, null);

    RakNeracaDisplayHelper helper = new RakNeracaDisplayHelper();
    List<RakDisplayRow> out =
        helper.apply(
            "001",
            List.of(
                RakDisplayRow.fromCoa(ownA, new BigDecimal("100")),
                RakDisplayRow.fromCoa(ownP, BigDecimal.ZERO),
                RakDisplayRow.fromCoa(cab2A, BigDecimal.ZERO),
                RakDisplayRow.fromCoa(cab2P, new BigDecimal("250")),
                RakDisplayRow.fromCoa(kas, new BigDecimal("1000"))));

    RakDisplayRow shownOwn =
        out.stream().filter(r -> r.coaId().equals(1L)).findFirst().orElseThrow();
    assertEquals(0, shownOwn.saldoNet().compareTo(new BigDecimal("100")));
    assertTrue(out.stream().noneMatch(r -> r.coaId().equals(2L)));
    RakDisplayRow shownP =
        out.stream().filter(r -> r.coaId().equals(4L)).findFirst().orElseThrow();
    assertEquals(0, shownP.saldoNet().compareTo(new BigDecimal("250")));
    assertTrue(out.stream().noneMatch(r -> r.coaId().equals(3L)));
    assertTrue(out.stream().anyMatch(r -> r.coaId().equals(5L)));
  }

  @Test
  void konsolidasiSisaSatuAngkaBukanDiLeaf() {
    ChartOfAccount a = leaf(1L, "109901", true, "001");
    ChartOfAccount p = leaf(2L, "209901", true, "001");
    ChartOfAccount kas = leaf(5L, "110001", false, null);

    RakNeracaDisplayHelper helper = new RakNeracaDisplayHelper();
    RakDisplayResult out =
        helper.present(
            RakNeracaDisplayHelper.MODE_KONSOLIDASI,
            List.of(
                RakDisplayRow.fromCoa(a, new BigDecimal("500001")),
                RakDisplayRow.fromCoa(p, new BigDecimal("500000")),
                RakDisplayRow.fromCoa(kas, new BigDecimal("100"))));

    assertEquals(0, out.sisaAktiva().compareTo(BigDecimal.ONE));
    assertEquals(0, out.sisaPassiva().compareTo(BigDecimal.ZERO));
    assertTrue(out.rows().stream().noneMatch(r -> r.coaId().equals(1L)));
    assertTrue(out.rows().stream().noneMatch(r -> r.coaId().equals(2L)));
    RakDisplayRow kasRow =
        out.rows().stream().filter(r -> r.coaId().equals(5L)).findFirst().orElseThrow();
    assertEquals(0, kasRow.saldoNet().compareTo(new BigDecimal("100")));
  }

  @Test
  void konsolidasiLintasUnitKlopMenjadiNol() {
    ChartOfAccount passiva001 = leaf(1L, "261101", true, "001");
    ChartOfAccount aktiva002 = leaf(2L, "161102", true, "002");
    ChartOfAccount kas = leaf(5L, "110001", false, null);

    RakDisplayResult out =
        new RakNeracaDisplayHelper()
            .present(
                RakNeracaDisplayHelper.MODE_KONSOLIDASI,
                List.of(
                    RakDisplayRow.fromCoa(passiva001, new BigDecimal("5000")),
                    RakDisplayRow.fromCoa(aktiva002, new BigDecimal("5000")),
                    RakDisplayRow.fromCoa(kas, new BigDecimal("100"))));

    assertEquals(0, out.sisaAktiva().compareTo(BigDecimal.ZERO));
    assertEquals(0, out.sisaPassiva().compareTo(BigDecimal.ZERO));
    assertTrue(out.rows().stream().noneMatch(RakDisplayRow::rak));
    assertTrue(out.rows().stream().anyMatch(r -> r.coaId().equals(5L)));
  }

  @Test
  void konsolidasiTidakKlopSisaDiSisiMenang() {
    ChartOfAccount a1 = leaf(1L, "161101", true, "001");
    ChartOfAccount a2 = leaf(2L, "161102", true, "002");
    ChartOfAccount p1 = leaf(3L, "261101", true, "001");
    ChartOfAccount p2 = leaf(4L, "261102", true, "002");

    RakDisplayResult out =
        new RakNeracaDisplayHelper()
            .present(
                RakNeracaDisplayHelper.MODE_KONSOLIDASI,
                List.of(
                    RakDisplayRow.fromCoa(a1, new BigDecimal("3000")),
                    RakDisplayRow.fromCoa(a2, new BigDecimal("2005")),
                    RakDisplayRow.fromCoa(p1, new BigDecimal("4000")),
                    RakDisplayRow.fromCoa(p2, new BigDecimal("1000"))));

    assertEquals(0, out.sisaAktiva().compareTo(new BigDecimal("5")));
    assertEquals(0, out.sisaPassiva().compareTo(BigDecimal.ZERO));
    assertTrue(out.rows().isEmpty());
  }

  private static ChartOfAccount leaf(Long id, String kode, boolean rak, String unit) {
    ChartOfAccount c = new ChartOfAccount();
    try {
      var f = ChartOfAccount.class.getDeclaredField("id");
      f.setAccessible(true);
      f.set(c, id);
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
    c.setKode(kode);
    c.setNama("COA " + kode);
    c.setLevel((short) 5);
    c.setRak(rak);
    c.setRakKodeCabang(unit);
    return c;
  }
}
