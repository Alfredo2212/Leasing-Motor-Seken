package com.motokredit.otorisasi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.common.web.ApiException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PersediaanJurnalPreviewPlanTest {

  @Test
  void tambahDebetPersediaanKreditLawan() {
    PersediaanJurnalPreviewPlan.Outcome out =
        PersediaanJurnalPreviewPlan.fromSnapshot(mutasi("TAMBAH", "1500000"), null);

    assertTrue(out.hasPair());
    PersediaanJurnalPreviewPlan.Pair pair = out.pair();
    assertEquals(11L, pair.debetId());
    assertEquals(22L, pair.kreditId());
    assertEquals(0, new BigDecimal("1500000").compareTo(pair.nominal()));
    assertEquals(PersediaanJurnalPreviewPlan.KET_TAMBAH, pair.keteranganSistem());
    assertEquals("Persediaan #7", pair.keteranganUser());
    assertEquals(JournalEventTypes.PERSEDIAAN_MUTASI, pair.eventType());
  }

  @Test
  void jualMembalikSisiDanMemakaiKeterangan() {
    PersediaanJurnalPreviewPlan.Outcome out =
        PersediaanJurnalPreviewPlan.fromSnapshot(mutasi("JUAL", "800000"), "  stok lama  ");

    PersediaanJurnalPreviewPlan.Pair pair = out.pair();
    assertEquals(22L, pair.debetId());
    assertEquals(11L, pair.kreditId());
    assertEquals(PersediaanJurnalPreviewPlan.KET_JUAL, pair.keteranganSistem());
    assertEquals("stok lama", pair.keteranganUser());
  }

  @Test
  void adjustNaikDebetLeafPersediaan() {
    Map<String, Object> snap = new HashMap<>();
    snap.put("subjek", "PERSEDIAAN");
    snap.put("persediaanId", 4);
    snap.put("coaDebetId", 11);
    snap.put("coaKreditId", 33);
    snap.put("hargaLama", "1000");
    snap.put("hargaBaru", "1500");

    PersediaanJurnalPreviewPlan.Pair pair = PersediaanJurnalPreviewPlan.fromSnapshot(snap, null).pair();
    assertEquals(11L, pair.debetId());
    assertEquals(33L, pair.kreditId());
    assertEquals(0, new BigDecimal("500").compareTo(pair.nominal()));
    assertEquals(PersediaanJurnalPreviewPlan.KET_ADJUST, pair.keteranganSistem());
    assertEquals("Δ harga Persediaan #4", pair.keteranganUser());
    assertEquals(JournalEventTypes.PERSEDIAAN_ADJUST, pair.eventType());
  }

  @Test
  void adjustTurunMembalikSisi() {
    Map<String, Object> snap = new HashMap<>();
    snap.put("subjek", "PERSEDIAAN");
    snap.put("persediaanId", 4);
    snap.put("coaDebetId", 11);
    snap.put("coaKreditId", 33);
    snap.put("hargaLama", "1500");
    snap.put("hargaBaru", "1000");

    PersediaanJurnalPreviewPlan.Pair pair = PersediaanJurnalPreviewPlan.fromSnapshot(snap, null).pair();
    assertEquals(33L, pair.debetId());
    assertEquals(11L, pair.kreditId());
    assertEquals(0, new BigDecimal("500").compareTo(pair.nominal()));
  }

  @Test
  void adjustTanpaDeltaTidakPunyaJurnal() {
    Map<String, Object> snap = new HashMap<>();
    snap.put("subjek", "PERSEDIAAN");
    snap.put("hargaLama", "1000");
    snap.put("hargaBaru", "1000");

    PersediaanJurnalPreviewPlan.Outcome out = PersediaanJurnalPreviewPlan.fromSnapshot(snap, null);
    assertFalse(out.hasPair());
    assertEquals(PersediaanJurnalPreviewPlan.NONE_TANPA_DELTA, out.noneMessage());
  }

  @Test
  void convertDebetTitipanKreditPersediaan() {
    Map<String, Object> snap = new HashMap<>();
    snap.put("subjek", "PERSEDIAAN_CONVERT");
    snap.put("persediaanId", 9L);
    snap.put("coaTitipanId", 44);
    snap.put("coaKreditPersediaanId", 11);
    snap.put("harga", "2500000");

    PersediaanJurnalPreviewPlan.Pair pair = PersediaanJurnalPreviewPlan.fromSnapshot(snap, null).pair();
    assertEquals(44L, pair.debetId());
    assertEquals(11L, pair.kreditId());
    assertEquals(0, new BigDecimal("2500000").compareTo(pair.nominal()));
    assertEquals(PersediaanJurnalPreviewPlan.KET_CONVERT, pair.keteranganSistem());
    assertEquals("Convert Persediaan #9 → Agunan", pair.keteranganUser());
    assertEquals(JournalEventTypes.PERSEDIAAN_CONVERT, pair.eventType());
  }

  @Test
  void convertLamaTetapMembacaCoaDebetKeluar() {
    Map<String, Object> snap = new HashMap<>();
    snap.put("subjek", "PERSEDIAAN_CONVERT");
    snap.put("persediaanId", 9L);
    snap.put("coaDebetKeluarId", 44);
    snap.put("coaKreditPersediaanId", 11);
    snap.put("harga", "2500000");

    PersediaanJurnalPreviewPlan.Pair pair = PersediaanJurnalPreviewPlan.fromSnapshot(snap, null).pair();
    assertEquals(44L, pair.debetId());
    assertEquals(11L, pair.kreditId());
  }

  @Test
  void mutasiTanpaHargaDitolak() {
    Map<String, Object> snap = mutasi("TAMBAH", "");
    assertThrows(ApiException.class, () -> PersediaanJurnalPreviewPlan.fromSnapshot(snap, null));
  }

  private static Map<String, Object> mutasi(String arah, String hargaTotal) {
    Map<String, Object> snap = new HashMap<>();
    snap.put("subjek", "PERSEDIAAN_MUTASI");
    snap.put("persediaanId", 7);
    snap.put("arah", arah);
    snap.put("hargaTotal", hargaTotal);
    snap.put("coaPersediaanId", 11);
    snap.put("coaLawanId", 22);
    return snap;
  }
}
