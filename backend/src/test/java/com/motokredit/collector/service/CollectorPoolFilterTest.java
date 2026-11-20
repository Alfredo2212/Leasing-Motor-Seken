package com.motokredit.collector.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.collector.domain.CollectorSettings;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CollectorPoolFilterTest {

  @Test
  void poolDefaultTanpaL() {
    CollectorSettings settings = defaults();
    assertFalse(CollectorPoolFilter.matchesPool(row(1, CollectorKol.L, "0"), settings));
    assertTrue(CollectorPoolFilter.matchesPool(row(1, CollectorKol.DPK, "0"), settings));
  }

  @Test
  void setoranButuhTitipanPositif() {
    CollectorSettings settings = defaults();
    assertFalse(CollectorPoolFilter.matchesSetoran(row(5, CollectorKol.DPK, "0"), settings));
    assertTrue(CollectorPoolFilter.matchesSetoran(row(5, CollectorKol.DPK, "1000"), settings));
  }

  @Test
  void nplBandInklusifTanpaKol() {
    CollectorSettings settings = defaults();
    assertFalse(CollectorPoolFilter.matchesNpl(row(79, CollectorKol.L, "0"), settings));
    assertTrue(CollectorPoolFilter.matchesNpl(row(80, CollectorKol.L, "0"), settings));
    assertTrue(CollectorPoolFilter.matchesNpl(row(90, CollectorKol.L, "0"), settings));
    assertFalse(CollectorPoolFilter.matchesNpl(row(91, CollectorKol.L, "0"), settings));
  }

  private static CollectorSettings defaults() {
    CollectorSettings row = new CollectorSettings();
    row.setPoolX(1);
    row.setPoolKolL(false);
    row.setPoolKolDpk(true);
    row.setPoolKolKl(true);
    row.setPoolKolD(true);
    row.setPoolKolM(true);
    row.setSetoranOn(true);
    row.setSetoranX(1);
    row.setSetoranKolL(false);
    row.setSetoranKolDpk(true);
    row.setSetoranKolKl(true);
    row.setSetoranKolD(true);
    row.setSetoranKolM(true);
    row.setNplOn(true);
    row.setNplXmin(80);
    row.setNplW(10);
    return row;
  }

  private static CollectorNorekRow row(int hari, short kol, String titipan) {
    return new CollectorNorekRow(
        1L, "CIF1", "Nama", "001", hari, kol, new BigDecimal(titipan));
  }
}
