package com.motokredit.suratpk.service;

import static com.motokredit.suratpk.model.SuratPkField.*;
import static com.motokredit.suratpk.service.SuratPkTestData.HARI_INI;
import static com.motokredit.suratpk.service.SuratPkTestData.rec;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.agunan.web.dto.AgunanResponse;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.web.dto.DebiturResponse;
import com.motokredit.loan.web.dto.LoanContractResponse;
import com.motokredit.suratpk.model.SuratPkData;
import com.motokredit.suratpk.model.SuratPkData.WilayahKtp;
import com.motokredit.suratpk.model.SuratPkField;
import com.motokredit.suratpk.model.SuratPkIsian;
import com.motokredit.suratpk.model.SuratPkJenis;
import com.motokredit.suratpk.model.SuratPkMapping;
import com.motokredit.suratpk.model.SuratPkMapping.Pilihan;
import com.motokredit.suratpk.model.SuratPkMappingKey;
import com.motokredit.suratpk.model.SuratPkSumber;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SuratPkMapperTest {

  private final SuratPkMapper mapper = new SuratPkMapper();

  private static SuratPkData lengkap() {
    return new SuratPkData(
        SuratPkTestData.kredit(),
        SuratPkTestData.nasabah(),
        new WilayahKtp("Ranai Kota", "Bunguran Timur", "Kabupaten Natuna"),
        SuratPkTestData.agunan(30L, "COMPLETE"),
        HARI_INI);
  }

  private static SuratPkMapping mapping(SuratPkMappingKey key, SuratPkSumber sumber, String k) {
    return new SuratPkMapping(Map.of(key, new Pilihan(sumber, k)));
  }

  @Test
  void mappingDefaultMengisiDataLengkap() {
    SuratPkMapper.Hasil hasil =
        mapper.hitung(
            lengkap(), mapping(SuratPkMappingKey.BERTEMPAT, SuratPkSumber.KONSTANTA, "Kota Uji"));
    SuratPkIsian i = hasil.isian();

    Map<SuratPkField, String> harap =
        Map.ofEntries(
            Map.entry(BERTEMPAT, "Kota Uji"),
            Map.entry(TANGGAL, "2026-05-25"),
            Map.entry(
                HARI_TANGGAL, "Senin tanggal dua puluh lima bulan Mei tahun dua ribu dua puluh enam"),
            Map.entry(JATUH_TEMPO_HARI, "25"),
            Map.entry(JATUH_TEMPO_BULAN, "Juni"),
            Map.entry(JATUH_TEMPO_TAHUN, "2026"),
            Map.entry(ID_COS, "REF/2026/00001"),
            Map.entry(NAMA, "Budi Santoso"),
            Map.entry(NIK, "2103010603640001"),
            Map.entry(TTL, "Tanjung, 06 Maret 1964"),
            Map.entry(TELEPON, "081234567890"),
            Map.entry(
                ALAMAT_KTP,
                "JL. Mawar RT/RW : 001/006 Kelurahan/Desa Ranai Kota Kecamatan Bunguran Timur"
                    + " Kabupaten Natuna"),
            Map.entry(PEKERJAAN, "Wiraswasta"),
            Map.entry(JABATAN, "Pemilik"),
            Map.entry(NAMA_PERUSAHAAN, "Toko Maju"),
            Map.entry(ALAMAT_PERUSAHAAN, "JL. Melati"),
            Map.entry(TELEPON_PERUSAHAAN, "0771654321"),
            Map.entry(PENGHASILAN, "6000000"),
            Map.entry(NAMA_IBU, "Siti"),
            Map.entry(BPKB_NAMA, "Andi"),
            Map.entry(BPKB_NOMOR, "B-001"),
            Map.entry(BPKB_TANGGAL, "2024-01-15"),
            Map.entry(MERK_TIPE, "Yamaha Lexi"),
            Map.entry(WARNA, "Hitam"),
            Map.entry(NOMOR_POLISI, "BP 1234 AB"),
            Map.entry(TAHUN, "2024"),
            Map.entry(NOMOR_MESIN, "MSN001"),
            Map.entry(NOMOR_RANGKA, "RGK001"),
            Map.entry(HARGA_OTR, "10500000"),
            Map.entry(UANG_MUKA, "4500000"),
            Map.entry(JANGKA_WAKTU, "12"));

    for (SuratPkField f : SuratPkField.values()) {
      assertEquals(harap.get(f), i.bentukBaku(f), f.kode());
    }
    assertFalse(i.ada(ALAMAT_SEKARANG), "J18 harus tetap rumus");
    assertEquals("Nasabah", hasil.sumber().get(NAMA));
    assertEquals("Agunan", hasil.sumber().get(WARNA));
    assertEquals("Kredit", hasil.sumber().get(HARGA_OTR));
    assertEquals("Isi manual", hasil.sumber().get(POKOK));
    assertEquals("Isi manual", hasil.sumber().get(PASANGAN_NAMA));
  }

  @Test
  void setiapFieldAmbiguPunyaSatuBarisMapping() {
    Set<SuratPkField> ambigu =
        Arrays.stream(SuratPkField.values())
            .filter(f -> f.jenis() == SuratPkJenis.AMBIGU)
            .collect(Collectors.toSet());
    Set<SuratPkField> terpetakan = EnumSet.noneOf(SuratPkField.class);
    for (SuratPkMappingKey key : SuratPkMappingKey.values()) {
      for (SuratPkField f : key.fields()) {
        assertTrue(terpetakan.add(f), f.kode());
      }
    }
    assertEquals(ambigu, terpetakan);
  }

  @Test
  void pilihanManualMengosongkanField() {
    SuratPkIsian i =
        mapper
            .hitung(lengkap(), mapping(SuratPkMappingKey.JATUH_TEMPO, SuratPkSumber.ISI_MANUAL, null))
            .isian();
    assertFalse(i.terisi(JATUH_TEMPO_HARI));
    assertFalse(i.terisi(JATUH_TEMPO_BULAN));
    assertFalse(i.terisi(JATUH_TEMPO_TAHUN));
    assertFalse(i.terisi(BERTEMPAT), "Tanpa default paket, Bertempat kosong");
  }

  @Test
  void dataKosongHanyaMengisiTanggal() {
    SuratPkData data =
        new SuratPkData(
            rec(LoanContractResponse.class),
            rec(DebiturResponse.class, "totalPenghasilan", BigDecimal.ZERO),
            null,
            null,
            HARI_INI);
    SuratPkMapper.Hasil hasil = mapper.hitung(data, SuratPkMapping.bawaan());
    for (SuratPkField f : SuratPkField.values()) {
      assertEquals(f == TANGGAL || f == HARI_TANGGAL, hasil.isian().terisi(f), f.kode());
    }
    assertEquals("Agunan", hasil.sumber().get(BPKB_NOMOR));
  }

  @Test
  void teleponRumahDipakaiBilaHpKosongDanNilaiTakValidDilewati() {
    SuratPkData data =
        new SuratPkData(
            rec(LoanContractResponse.class, "hargaKendaraan", new BigDecimal("1E16")),
            rec(DebiturResponse.class, "nomorHandphone", " ", "teleponRumah", "0771123456"),
            WilayahKtp.KOSONG,
            rec(AgunanResponse.class, "bpkbTanggalDikeluarkan", LocalDate.of(1800, 1, 1)),
            HARI_INI);
    SuratPkIsian i = mapper.hitung(data, SuratPkMapping.bawaan()).isian();
    assertEquals("0771123456", i.teks(TELEPON));
    assertNull(i.angka(HARGA_OTR));
    assertNull(i.tanggal(BPKB_TANGGAL));
  }

  @Test
  void semuaPilihanSumberMengisiNilainya() {
    SuratPkData data =
        new SuratPkData(
            rec(
                LoanContractResponse.class,
                "noReferensiInternal", "REF1",
                "nomorKontrak", "KTR1",
                "nomorRekeningKredit", "REK1",
                "tanggalMulai", LocalDate.of(2026, 6, 25)),
            rec(
                DebiturResponse.class,
                "cif", "CIF1",
                "nomorHandphone", "0812",
                "teleponRumah", "0771",
                "domisiliBerbedaKtp", true,
                "domAlamatLengkap", "JL. Kenanga",
                "domRt", "002",
                "domRw", "003",
                "statusPekerjaan", "Wirausaha",
                "bidangUsaha", "Perdagangan",
                "penghasilanPokok", new BigDecimal("500"),
                "totalPenghasilan", new BigDecimal("700")),
            null,
            SuratPkTestData.agunan(30L, "COMPLETE"),
            HARI_INI,
            new SuratPkData.Tambahan(
                new WilayahKtp("Sedanau", "Bunguran Barat", "Kabupaten Natuna"),
                "Cabang Ranai",
                "Pengunduh",
                "Penyimpan"));
    Map<SuratPkSumber, String> harap =
        Map.ofEntries(
            Map.entry(SuratPkSumber.KONSTANTA, "Tetap"),
            Map.entry(SuratPkSumber.NAMA_CABANG, "Cabang Ranai"),
            Map.entry(SuratPkSumber.NO_REFERENSI, "REF1"),
            Map.entry(SuratPkSumber.NO_KONTRAK, "KTR1"),
            Map.entry(SuratPkSumber.NO_REKENING, "REK1"),
            Map.entry(SuratPkSumber.CIF, "CIF1"),
            Map.entry(SuratPkSumber.TANGGAL_SISTEM, SuratPkFormatter.hariTanggal(HARI_INI)),
            Map.entry(SuratPkSumber.TANGGAL_MULAI, "25"),
            Map.entry(SuratPkSumber.HP, "0812"),
            Map.entry(SuratPkSumber.TELEPON_RUMAH, "0771"),
            Map.entry(SuratPkSumber.HP_LALU_TELEPON_RUMAH, "0812"),
            Map.entry(
                SuratPkSumber.DOMISILI_JIKA_BEDA,
                "JL. Kenanga RT/RW : 002/003 Kelurahan/Desa Sedanau Kecamatan Bunguran Barat"
                    + " Kabupaten Natuna"),
            Map.entry(SuratPkSumber.STATUS_PEKERJAAN, "Wirausaha"),
            Map.entry(SuratPkSumber.BIDANG_USAHA, "Perdagangan"),
            Map.entry(SuratPkSumber.STATUS_DAN_BIDANG, "Wirausaha - Perdagangan"),
            Map.entry(SuratPkSumber.TOTAL_PENGHASILAN, "700"),
            Map.entry(SuratPkSumber.PENGHASILAN_POKOK, "500"),
            Map.entry(SuratPkSumber.ATAS_NAMA_BPKB, "Andi"),
            Map.entry(SuratPkSumber.PEMILIK_BPKB, "Orang Lain"),
            Map.entry(SuratPkSumber.USER_PENGUNDUH, "Pengunduh"),
            Map.entry(SuratPkSumber.USER_PENYIMPAN, "Penyimpan"));
    Set<SuratPkSumber> teruji = EnumSet.of(SuratPkSumber.ISI_MANUAL, SuratPkSumber.RUMUS_SALIN_KTP);
    for (SuratPkMappingKey key : SuratPkMappingKey.values()) {
      for (SuratPkSumber s : key.pilihan()) {
        SuratPkIsian i = mapper.hitung(data, mapping(key, s, "Tetap")).isian();
        assertEquals(harap.get(s), i.bentukBaku(key.fields().get(0)), s.name());
        teruji.add(s);
      }
    }
    assertEquals(EnumSet.allOf(SuratPkSumber.class), teruji);
  }

  @Test
  void alamatSekarangHanyaMempertahankanRumusBilaMenyalinKtp() {
    SuratPkMappingKey key = SuratPkMappingKey.ALAMAT_SEKARANG;
    assertFalse(
        mapper
            .hitung(lengkap(), mapping(key, SuratPkSumber.DOMISILI_JIKA_BEDA, null))
            .isian()
            .ada(ALAMAT_SEKARANG));
    SuratPkIsian manual =
        mapper.hitung(lengkap(), mapping(key, SuratPkSumber.ISI_MANUAL, null)).isian();
    assertTrue(manual.ada(ALAMAT_SEKARANG));
    assertFalse(manual.terisi(ALAMAT_SEKARANG));

    SuratPkData bedaKosong =
        new SuratPkData(
            SuratPkTestData.kredit(),
            rec(DebiturResponse.class, "domisiliBerbedaKtp", true),
            null,
            null,
            HARI_INI);
    SuratPkIsian kosong =
        mapper.hitung(bedaKosong, mapping(key, SuratPkSumber.DOMISILI_JIKA_BEDA, null)).isian();
    assertTrue(kosong.ada(ALAMAT_SEKARANG));
    assertFalse(kosong.terisi(ALAMAT_SEKARANG));
  }

  @Test
  void defaultDevDibacaDariFile(@TempDir Path dir) throws IOException {
    DevSuratPkPaket paket = new DevSuratPkPaket(dir.toString(), new ObjectMapper());
    assertEquals(
        SuratPkSumber.ISI_MANUAL, paket.mappingDefault().untuk(SuratPkMappingKey.BERTEMPAT).sumber());

    Path file = dir.resolve(DevSuratPkPaket.FILE_DEFAULT);
    Files.writeString(
        file, "{\"mapping\":{\"BERTEMPAT\":{\"sumber\":\"KONSTANTA\",\"konstanta\":\"Kota Uji\"}}}");
    assertEquals(
        new Pilihan(SuratPkSumber.KONSTANTA, "Kota Uji"),
        paket.mappingDefault().untuk(SuratPkMappingKey.BERTEMPAT));

    Files.writeString(file, "{\"mapping\":{\"POKOK\":{\"sumber\":\"KONSTANTA\"}}}");
    assertThrows(ApiException.class, paket::mappingDefault);
    Files.writeString(file, "bukan json");
    assertThrows(ApiException.class, paket::mappingDefault);
  }
}
