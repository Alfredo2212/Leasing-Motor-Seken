package com.motokredit.suratpk.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.common.web.ApiException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class SuratPkFieldTest {

  @Test
  void katalog_selUnikDanTanpaSelRumus() {
    Set<String> sel =
        Arrays.stream(SuratPkField.values()).map(SuratPkField::sel).collect(Collectors.toSet());
    assertEquals(53, sel.size());
    assertEquals(SuratPkField.values().length, sel.size());
    for (String terlarang : List.of("R8", "AN8", "R10", "AF7", "AD10", "AE10", "K50", "L51")) {
      assertFalse(sel.contains(terlarang), terlarang);
    }
    int total = 0;
    for (SuratPkBagian bagian : SuratPkBagian.values()) {
      total += SuratPkField.perBagian(bagian).size();
    }
    assertEquals(53, total);
  }

  @Test
  void katalog_hanyaDuaPengecualianRumus() {
    List<SuratPkField> pengecualian =
        Arrays.stream(SuratPkField.values())
            .filter(f -> f.aturanRumus() != SuratPkAturanRumus.TOLAK)
            .toList();
    assertEquals(List.of(SuratPkField.TANGGAL, SuratPkField.ALAMAT_SEKARANG), pengecualian);
  }

  @Test
  void dariKode() {
    assertEquals(Optional.of(SuratPkField.NIK), SuratPkField.dariKode("NIK"));
    assertTrue(SuratPkField.dariKode("TIDAK_ADA").isEmpty());
    assertTrue(SuratPkField.dariKode(null).isEmpty());
  }

  @Test
  void isian_membacaBentukBaku() {
    SuratPkIsian isian =
        new SuratPkIsian()
            .isi(SuratPkField.NAMA, "  Budi  ")
            .isi(SuratPkField.HARGA_OTR, "10500000.50")
            .isi(SuratPkField.BPKB_TANGGAL, "2025-10-09")
            .isi(SuratPkField.JABATAN, "   ");
    assertEquals("Budi", isian.teks(SuratPkField.NAMA));
    assertEquals(new BigDecimal("10500000.50"), isian.angka(SuratPkField.HARGA_OTR));
    assertEquals(LocalDate.of(2025, 10, 9), isian.tanggal(SuratPkField.BPKB_TANGGAL));
    assertTrue(isian.ada(SuratPkField.JABATAN));
    assertFalse(isian.terisi(SuratPkField.JABATAN));
    assertFalse(isian.ada(SuratPkField.ADM));
  }

  @Test
  void isian_menolakNilaiTidakValid() {
    SuratPkIsian isian = new SuratPkIsian();
    for (String angka : List.of("-", "abc", "1e9", "10.500.000", "1000000000000000")) {
      ApiException ex =
          assertThrows(ApiException.class, () -> isian.isi(SuratPkField.BUNGA, angka));
      assertEquals("Bunga Piutang Sewa Beli harus berupa angka.", ex.getMessage());
    }
    assertThrows(ApiException.class, () -> isian.isi(SuratPkField.BPKB_TANGGAL, "2026-02-30"));
    assertThrows(ApiException.class, () -> isian.isi(SuratPkField.BPKB_TANGGAL, "1800-01-01"));
    assertThrows(
        ApiException.class,
        () -> isian.isi(SuratPkField.POKOK, new BigDecimal("1000000000000000")));
    assertThrows(
        IllegalArgumentException.class, () -> isian.isi(SuratPkField.NAMA, BigDecimal.ONE));
  }
}
