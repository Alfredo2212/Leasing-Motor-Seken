package com.motokredit.suratpk.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.motokredit.suratpk.service.SuratPkFormatter.JatuhTempo;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class SuratPkFormatterTest {

  @Test
  void hariTanggal() {
    assertEquals(
        "Senin tanggal dua puluh lima bulan Mei tahun dua ribu dua puluh enam",
        SuratPkFormatter.hariTanggal(LocalDate.of(2026, 5, 25)));
    assertEquals(
        "Minggu tanggal sebelas bulan Oktober tahun dua ribu dua puluh enam",
        SuratPkFormatter.hariTanggal(LocalDate.of(2026, 10, 11)));
    assertEquals(
        "Jumat tanggal satu bulan Januari tahun seribu sembilan ratus sembilan puluh sembilan",
        SuratPkFormatter.hariTanggal(LocalDate.of(1999, 1, 1)));
    assertNull(SuratPkFormatter.hariTanggal(null));
  }

  @Test
  void terbilang() {
    assertEquals("sepuluh", SuratPkFormatter.terbilang(10));
    assertEquals("sebelas", SuratPkFormatter.terbilang(11));
    assertEquals("dua belas", SuratPkFormatter.terbilang(12));
    assertEquals("tiga puluh", SuratPkFormatter.terbilang(30));
    assertEquals("seratus satu", SuratPkFormatter.terbilang(101));
    assertEquals("dua ratus lima belas", SuratPkFormatter.terbilang(215));
    assertEquals("dua ribu", SuratPkFormatter.terbilang(2000));
    assertEquals("dua ribu seratus", SuratPkFormatter.terbilang(2100));
  }

  @Test
  void tempatTanggalLahir() {
    LocalDate lahir = LocalDate.of(1964, 3, 6);
    assertEquals("Tanjung, 06 Maret 1964", SuratPkFormatter.tempatTanggalLahir("Tanjung", lahir));
    assertEquals("Tanjung", SuratPkFormatter.tempatTanggalLahir(" Tanjung ", null));
    assertEquals("06 Maret 1964", SuratPkFormatter.tempatTanggalLahir("", lahir));
    assertNull(SuratPkFormatter.tempatTanggalLahir(null, null));
  }

  @Test
  void alamat() {
    assertEquals(
        "JL. Mawar RT/RW : 001/006 Kelurahan/Desa Ranai Kota Kecamatan Bunguran Timur"
            + " Kabupaten Natuna",
        SuratPkFormatter.alamat(
            "JL. Mawar", "001", "006", "Ranai Kota", "Bunguran Timur", "Kabupaten Natuna"));
    assertEquals(
        "JL. Mawar No. 2 RT/RW : 001/- Kota Batam",
        SuratPkFormatter.alamat("JL. Mawar\nNo. 2", "001", null, " ", null, "Kota Batam"));
    assertNull(SuratPkFormatter.alamat(null, "", " ", null, null, null));
  }

  @Test
  void merkTipe() {
    assertEquals("Yamaha Lexi", SuratPkFormatter.merkTipe("Yamaha", "Lexi"));
    assertEquals("Yamaha", SuratPkFormatter.merkTipe("Yamaha", null));
    assertNull(SuratPkFormatter.merkTipe(null, " "));
  }

  @Test
  void jatuhTempo() {
    assertEquals(
        new JatuhTempo(25, "Juni", "2026"),
        SuratPkFormatter.jatuhTempo(LocalDate.of(2026, 6, 25)));
    assertNull(SuratPkFormatter.jatuhTempo(null));
  }
}
