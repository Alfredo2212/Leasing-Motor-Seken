package com.motokredit.accounting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.accounting.service.RakNeracaDisplayHelper;
import com.motokredit.accounting.service.RakNeracaDisplayHelper.NoMinusResult;
import com.motokredit.accounting.service.RakNeracaDisplayHelper.RakDisplayRow;
import com.motokredit.cabang.service.RakGateService;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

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
  void sliceHideOwnDanNoMinusUnitLain() {
    ChartOfAccount ownA = leaf(1L, "109901", true, "001");
    ChartOfAccount ownP = leaf(2L, "209901", true, "001");
    ChartOfAccount cab2A = leaf(3L, "109902", true, "002");
    ChartOfAccount cab2P = leaf(4L, "209902", true, "002");
    ChartOfAccount kas = leaf(5L, "110001", false, null);

    RakGateService gate =
        new RakGateService(null, null) {
          @Override
          public ChartOfAccount requireRakAktiva(String kodeCabang) {
            if ("001".equals(kodeCabang)) {
              return ownA;
            }
            throw new ApiException(HttpStatus.BAD_REQUEST, "missing");
          }

          @Override
          public ChartOfAccount requireRakPassiva(String kodeCabang) {
            if ("001".equals(kodeCabang)) {
              return ownP;
            }
            throw new ApiException(HttpStatus.BAD_REQUEST, "missing");
          }
        };

    RakNeracaDisplayHelper helper = new RakNeracaDisplayHelper(gate);
    List<RakDisplayRow> out =
        helper.apply(
            "001",
            List.of(
                RakDisplayRow.fromCoa(ownA, new BigDecimal("10")),
                RakDisplayRow.fromCoa(ownP, new BigDecimal("10")),
                RakDisplayRow.fromCoa(cab2A, BigDecimal.ZERO),
                RakDisplayRow.fromCoa(cab2P, new BigDecimal("250")),
                RakDisplayRow.fromCoa(kas, new BigDecimal("1000"))));

    assertTrue(out.stream().noneMatch(r -> r.coaId().equals(1L) || r.coaId().equals(2L)));
    RakDisplayRow shownP =
        out.stream().filter(r -> r.coaId().equals(4L)).findFirst().orElseThrow();
    assertEquals(0, shownP.saldoNet().compareTo(new BigDecimal("250")));
    assertTrue(out.stream().noneMatch(r -> r.coaId().equals(3L)));
    assertTrue(out.stream().anyMatch(r -> r.coaId().equals(5L)));
  }

  @Test
  void konsolidasiEliminasiRakSpek42() {
    ChartOfAccount a = leaf(1L, "109901", true, "001");
    ChartOfAccount p = leaf(2L, "209901", true, "001");
    ChartOfAccount kas = leaf(5L, "110001", false, null);

    RakNeracaDisplayHelper helper = new RakNeracaDisplayHelper(new RakGateService(null, null));
    List<RakDisplayRow> out =
        helper.apply(
            RakNeracaDisplayHelper.MODE_KONSOLIDASI,
            List.of(
                RakDisplayRow.fromCoa(a, new BigDecimal("500001")),
                RakDisplayRow.fromCoa(p, new BigDecimal("500000")),
                RakDisplayRow.fromCoa(kas, new BigDecimal("100"))));

    RakDisplayRow leftA =
        out.stream().filter(r -> r.coaId().equals(1L)).findFirst().orElseThrow();
    assertEquals(0, leftA.saldoNet().compareTo(BigDecimal.ONE));
    assertTrue(out.stream().noneMatch(r -> r.coaId().equals(2L)));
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
