package com.motokredit.scoring.service;

import static com.motokredit.scoring.service.ScoringTestData.bd;
import static com.motokredit.scoring.service.ScoringTestData.budiman;
import static com.motokredit.scoring.service.ScoringTestData.konsumsiBudiman;
import static com.motokredit.scoring.service.ScoringTestData.pemohon;
import static com.motokredit.scoring.service.ScoringTestData.pemohonBudiman;
import static com.motokredit.scoring.service.ScoringTestData.skala;
import static com.motokredit.scoring.service.ScoringTestData.sumber;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.scoring.model.Aspek5C;
import com.motokredit.scoring.model.JenisPemohon;
import com.motokredit.scoring.model.KategoriKelayakan;
import com.motokredit.scoring.model.KepemilikanAgunan;
import com.motokredit.scoring.model.KolomBobot;
import com.motokredit.scoring.model.ScoringHasil;
import com.motokredit.scoring.model.ScoringHasil.AspekHasil;
import com.motokredit.scoring.model.ScoringHasil.IndikatorHasil;
import com.motokredit.scoring.model.ScoringInput;
import com.motokredit.scoring.model.ScoringInput.KeuanganInput;
import com.motokredit.scoring.model.ScoringInput.KeuanganTahunInput;
import com.motokredit.scoring.model.ScoringParameterData;
import com.motokredit.scoring.model.ScoringParameterDefaults;
import com.motokredit.scoring.model.SkemaKredit;
import com.motokredit.scoring.model.StatusRasio;
import com.motokredit.scoring.model.TipeIndikator;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class ScoringCalculatorTest {

  private static final ScoringParameterData PARAM = ScoringParameterDefaults.create();

  private final ScoringCalculator calculator = new ScoringCalculator();

  @Test
  void sampelExcel_usulanDipaksa() {
    ScoringHasil h = calculator.hitung(budiman(true), PARAM);

    assertEquals(3, h.nilaiAgunan().jumlahSumberHarga());
    assertEquals(bd("21000000.00"), h.nilaiAgunan().hargaRataRata());
    assertEquals(bd("2100000.00"), h.nilaiAgunan().jumlahPengurang());
    assertEquals(bd("2310000.00"), h.nilaiAgunan().jumlahPenambah());
    assertEquals(bd("21210000.00"), h.nilaiAgunan().nilaiAgunan());
    assertEquals(bd("21210000.00"), h.nilaiAgunan().hasilTaksasi());
    assertEquals(bd("70"), h.nilaiAgunan().nilaiLikuidasiPersen());
    assertEquals(bd("14847000.00"), h.nilaiAgunan().nilaiLikuidasi());

    assertEquals(bd("15000000.00"), h.konsumsi().totalPenghasilan());
    assertEquals(bd("10000000.00"), h.konsumsi().totalPengeluaran());
    assertEquals(bd("5000000.00"), h.konsumsi().saldoDana());
    assertEquals(bd("1500000.00"), h.konsumsi().danaTersedia());
    assertEquals(24, h.konsumsi().jangkaWaktuBulan());
    assertEquals(bd("2.8"), h.konsumsi().sukuBungaFlatPerBulanPersen());
    assertEquals(bd("21531100.48"), h.konsumsi().plafonTertinggi());
    assertEquals(bd("21531100.48"), h.konsumsi().usulanPlafon());
    assertFalse(h.konsumsi().usulanMelebihiPlafon());
    assertEquals(bd("13000000.00"), h.konsumsi().rencanaUsulan().permohonanKredit());
    assertEquals(bd("14847000.00"), h.konsumsi().rencanaUsulan().nilaiAgunan());

    assertEquals(bd("0.69"), h.collateralDetail().rasioAgunan());
    assertEquals(3, h.collateral().indikator().get(0).skala());
    assertEquals(1, h.collateral().indikator().get(1).skala());
    assertEquals(bd("1.20"), h.collateral().skor());

    assertEquals(bd("3.60"), h.character().skor());
    assertEquals(KolomBobot.PERORANGAN, h.capacity().kolomBobot());
    assertEquals(bd("3.00"), h.capacity().skor());
    assertEquals(bd("0.00"), h.capital().skor());
    assertEquals(bd("1.00"), h.condition().skor());
    for (Aspek5C aspek : Aspek5C.values()) {
      assertTrue(h.aspek(aspek).lengkap(), aspek.name());
    }

    List<BigDecimal> hasilRekap =
        h.rekap().baris().stream().map(ScoringHasil.RekapBarisHasil::hasil).toList();
    assertEquals(
        List.of(bd("1.08"), bd("0.90"), bd("0.00"), bd("0.20"), bd("0.24")), hasilRekap);
    assertEquals(bd("2.42"), h.rekap().totalSkor());
    assertEquals(KategoriKelayakan.KURANG_LAYAK, h.rekap().kategoriSkor());
    assertTrue(h.rekap().overrideCollateral());
    assertEquals(KategoriKelayakan.TIDAK_LAYAK, h.rekap().kategoriAkhir());
    assertEquals("Tidak layak", h.rekap().kesimpulan());
    assertEquals(ScoringCalculator.KALIMAT_OVERRIDE_COLLATERAL, h.rekap().kalimatKesimpulan());
    assertTrue(h.rekap().lengkap());
  }

  @Test
  void sampelExcel_usulanDefault() {
    ScoringHasil h = calculator.hitung(budiman(false), PARAM);

    assertEquals(bd("13000000.00"), h.konsumsi().usulanPlafon());
    assertEquals(bd("1.14"), h.collateralDetail().rasioAgunan());
    assertEquals(4, h.collateral().indikator().get(1).skala());
    assertEquals(bd("3.90"), h.collateral().skor());
    assertEquals(bd("2.96"), h.rekap().totalSkor());
    assertFalse(h.rekap().overrideCollateral());
    assertEquals(KategoriKelayakan.KURANG_LAYAK, h.rekap().kategoriAkhir());
    assertEquals("Hasil penilaian: Kurang layak", h.rekap().kalimatKesimpulan());
  }

  @Test
  void sumberKosongAtauNolDiabaikan() {
    ScoringInput in =
        ScoringTestData.withAgunan(
            budiman(false),
            ScoringTestData.agunanDenganSumber(
                ScoringTestData.agunanBudiman(),
                List.of(sumber("A", "20000000"), sumber("B", null), sumber("C", "0"))));
    ScoringHasil h = calculator.hitung(in, PARAM);
    assertEquals(1, h.nilaiAgunan().jumlahSumberHarga());
    assertEquals(bd("20000000.00"), h.nilaiAgunan().hargaRataRata());

    ScoringInput dua =
        ScoringTestData.withAgunan(
            budiman(false),
            ScoringTestData.agunanDenganSumber(
                ScoringTestData.agunanBudiman(),
                List.of(sumber("A", "20000000"), sumber("B", "21000000"), sumber("C", null))));
    assertEquals(
        bd("20500000.00"), calculator.hitung(dua, PARAM).nilaiAgunan().hargaRataRata());
  }

  @Test
  void tanpaAgunan_taksasiNolDanRasioSkala1() {
    ScoringInput in =
        ScoringTestData.withPemohon(
            budiman(false),
            pemohon(
                pemohonBudiman(),
                JenisPemohon.PERORANGAN,
                "Tanpa Agunan",
                KepemilikanAgunan.MILIK_PEMOHON,
                SkemaKredit.NON_KTA));
    ScoringHasil h = calculator.hitung(in, PARAM);

    assertTrue(h.nilaiAgunan().tanpaAgunan());
    assertEquals(bd("21210000.00"), h.nilaiAgunan().nilaiAgunan());
    assertEquals(bd("0.00"), h.nilaiAgunan().hasilTaksasi());
    assertEquals(bd("0.00"), h.nilaiAgunan().nilaiLikuidasi());
    assertEquals(bd("0.00"), h.collateralDetail().rasioAgunan());
    assertEquals(1, h.collateral().indikator().get(0).skala());
    assertEquals(1, h.collateral().indikator().get(1).skala());
    assertEquals(bd("1.00"), h.collateral().skor());
  }

  @Test
  void tanpaAgunan_tanpaSumberTetapDapatRasio() {
    ScoringInput in =
        ScoringTestData.withAgunan(
            ScoringTestData.withPemohon(
                budiman(false),
                pemohon(
                    pemohonBudiman(),
                    JenisPemohon.PERORANGAN,
                    "tanpa agunan",
                    KepemilikanAgunan.MILIK_PEMOHON,
                    SkemaKredit.NON_KTA)),
            null);
    ScoringHasil h = calculator.hitung(in, PARAM);
    assertEquals(StatusRasio.OK, h.collateral().indikator().get(1).statusAcuan());
    assertEquals(1, h.collateral().indikator().get(1).skala());
  }

  @Test
  void milikPihakLain_dikurangi10Persen() {
    ScoringInput in =
        ScoringTestData.withPemohon(
            budiman(false),
            pemohon(
                pemohonBudiman(),
                JenisPemohon.PERORANGAN,
                "BPKB",
                KepemilikanAgunan.MILIK_PIHAK_LAIN,
                SkemaKredit.NON_KTA));
    ScoringHasil h = calculator.hitung(in, PARAM);

    assertTrue(h.collateralDetail().milikPihakLain());
    assertEquals(bd("3.90"), h.collateralDetail().subtotal());
    assertEquals(bd("10"), h.collateralDetail().faktorPengurangPersen());
    assertEquals(bd("0.39"), h.collateralDetail().nilaiPengurang());
    assertEquals(bd("3.51"), h.collateralDetail().skor());
    assertEquals(bd("3.51"), h.collateral().skor());
    assertEquals(bd("3.90"), h.collateral().jumlahHasil());
  }

  @Test
  void batasKategori() {
    List<BigDecimal> batas = PARAM.batasAtasKategori();
    assertEquals(KategoriKelayakan.TIDAK_LAYAK, ScoringCalculator.kategori(bd("0.00"), batas));
    assertEquals(KategoriKelayakan.TIDAK_LAYAK, ScoringCalculator.kategori(bd("2.00"), batas));
    assertEquals(KategoriKelayakan.KURANG_LAYAK, ScoringCalculator.kategori(bd("2.01"), batas));
    assertEquals(KategoriKelayakan.KURANG_LAYAK, ScoringCalculator.kategori(bd("3.00"), batas));
    assertEquals(KategoriKelayakan.CUKUP_LAYAK, ScoringCalculator.kategori(bd("3.01"), batas));
    assertEquals(KategoriKelayakan.CUKUP_LAYAK, ScoringCalculator.kategori(bd("3.80"), batas));
    assertEquals(KategoriKelayakan.LAYAK, ScoringCalculator.kategori(bd("3.81"), batas));
    assertEquals(KategoriKelayakan.LAYAK, ScoringCalculator.kategori(bd("4.80"), batas));
    assertEquals(KategoriKelayakan.SANGAT_LAYAK, ScoringCalculator.kategori(bd("4.81"), batas));
    assertEquals(KategoriKelayakan.SANGAT_LAYAK, ScoringCalculator.kategori(bd("5.00"), batas));
  }

  @Test
  void kta_tidakKenaOverrideCollateral() {
    ScoringInput in =
        ScoringTestData.withPemohon(
            budiman(true),
            pemohon(
                pemohonBudiman(),
                JenisPemohon.PERORANGAN,
                "BPKB",
                KepemilikanAgunan.MILIK_PEMOHON,
                SkemaKredit.KTA));
    ScoringHasil h = calculator.hitung(in, PARAM);

    assertEquals(bd("1.20"), h.collateral().skor());
    // KTA Non Pengusaha 50/30/0/20/0: 1.80 + 0.90 + 0 + 0.20 + 0
    assertEquals(bd("2.90"), h.rekap().totalSkor());
    assertFalse(h.rekap().overrideCollateral());
    assertEquals("Hasil penilaian: Kurang layak", h.rekap().kalimatKesimpulan());
  }

  @Test
  void nonKta_collateralSamaDenganMinimumTidakKenaOverride() {
    // Rasio 14.847.000 / 15.500.000 = 0.96 → skala 3; Collateral 0.1×3 + 0.9×3 = 3.00
    ScoringInput in =
        ScoringTestData.withKonsumsi(budiman(false), konsumsiBudiman(true, bd("15500000")));
    ScoringHasil h = calculator.hitung(in, PARAM);

    assertEquals(bd("0.96"), h.collateralDetail().rasioAgunan());
    assertEquals(bd("3.00"), h.collateral().skor());
    assertFalse(h.rekap().overrideCollateral());
  }

  @Test
  void capacityBadanUsaha_skalaOtomatisDiTiapBatas() {
    ScoringParameterData.AmbangCapacity a = PARAM.ambangCapacity();
    assertBatasLebihDari(a.pertumbuhanAsetPersen());
    assertBatasLebihDari(a.npmPersen());
    assertBatasLebihDari(a.iscr());
    assertBatasLebihDari(a.dscr());
  }

  private static void assertBatasLebihDari(List<BigDecimal> ambang) {
    BigDecimal sedikit = bd("0.01");
    assertEquals(1, ScoringCalculator.skalaLebihDari(ambang.get(0).subtract(sedikit), ambang));
    for (int i = 0; i < 4; i++) {
      BigDecimal t = ambang.get(i);
      assertEquals(i + 1, ScoringCalculator.skalaLebihDari(t, ambang), "tepat di " + t);
      assertEquals(i + 2, ScoringCalculator.skalaLebihDari(t.add(sedikit), ambang), "di atas " + t);
    }
  }

  @Test
  void capacityBadanUsaha_endToEnd() {
    KeuanganTahunInput ini =
        new KeuanganTahunInput(
            bd("115"), bd("2400"), bd("90"), bd("120"), bd("50"), bd("50"));
    KeuanganTahunInput lalu =
        new KeuanganTahunInput(bd("100"), bd("2000"), bd("80"), bd("100"), bd("40"), bd("40"));
    ScoringInput in =
        ScoringTestData.withCapacity(
            ScoringTestData.withPemohon(
                budiman(false),
                pemohon(
                    pemohonBudiman(),
                    JenisPemohon.BADAN_USAHA,
                    "BPKB",
                    KepemilikanAgunan.MILIK_PEMOHON,
                    SkemaKredit.NON_KTA)),
            new KeuanganInput(2025, ini, lalu),
            skala(4, 5));
    ScoringHasil h = calculator.hitung(in, PARAM);

    assertEquals(2024, h.keuangan().tahunSebelumnya());
    assertEquals(bd("15.00"), h.keuangan().pertumbuhanAsetPersen().nilai());
    assertEquals(bd("5.00"), h.keuangan().tahunIni().npmPersen().nilai());
    assertEquals(bd("1.80"), h.keuangan().tahunIni().iscr().nilai());
    assertEquals(bd("1.20"), h.keuangan().tahunIni().dscr().nilai());
    assertEquals(bd("5.00"), h.keuangan().tahunLalu().npmPersen().nilai());
    assertEquals(bd("2.00"), h.keuangan().tahunLalu().iscr().nilai());
    assertEquals(bd("1.25"), h.keuangan().tahunLalu().dscr().nilai());

    AspekHasil c = h.capacity();
    assertEquals(KolomBobot.BADAN_USAHA, c.kolomBobot());
    // Tepat di ambang = skala di bawahnya (strict >)
    assertEquals(List.of(4, 5, 4, 4, 3, 2), c.indikator().stream().map(IndikatorHasil::skala).toList());
    // 0.8 + 1.0 + 0.4 + 0.4 + 0.3 + 0.6
    assertEquals(bd("3.50"), c.skor());
    assertTrue(c.lengkap());
  }

  @Test
  void capacityBadanUsaha_dataKosongTidakMenghasilkanSkala() {
    ScoringInput in =
        ScoringTestData.withCapacity(
            ScoringTestData.withPemohon(
                budiman(false),
                pemohon(
                    pemohonBudiman(),
                    JenisPemohon.BADAN_USAHA,
                    "BPKB",
                    KepemilikanAgunan.MILIK_PEMOHON,
                    SkemaKredit.NON_KTA)),
            new KeuanganInput(
                2025,
                new KeuanganTahunInput(bd("100"), bd("0"), bd("10"), bd("5"), null, bd("0")),
                null),
            skala(4, 5));
    AspekHasil c = calculator.hitung(in, PARAM).capacity();

    IndikatorHasil pertumbuhan = c.indikator().get(2);
    IndikatorHasil npm = c.indikator().get(3);
    IndikatorHasil iscr = c.indikator().get(4);
    IndikatorHasil dscr = c.indikator().get(5);
    assertEquals(TipeIndikator.PERTUMBUHAN_ASET, pertumbuhan.tipe());
    assertEquals(StatusRasio.DATA_BELUM_LENGKAP, pertumbuhan.statusAcuan());
    assertEquals(StatusRasio.TIDAK_DAPAT_DIHITUNG, npm.statusAcuan());
    assertEquals(StatusRasio.TIDAK_DAPAT_DIHITUNG, iscr.statusAcuan());
    assertEquals(StatusRasio.DATA_BELUM_LENGKAP, dscr.statusAcuan());
    for (IndikatorHasil r : List.of(pertumbuhan, npm, iscr, dscr)) {
      assertNull(r.skala());
      assertNull(r.hasil());
    }
    // Skor parsial dari indikator manual saja: 0.2×4 + 0.2×5
    assertEquals(bd("1.80"), c.skor());
    assertFalse(c.lengkap());
  }

  @Test
  void rumusPlafonTertinggi() {
    assertEquals(
        bd("21531100.48"), ScoringCalculator.plafonTertinggi(bd("1500000.00"), 24, bd("2.8")));
    // 36 × 1.000.000 / 1.9 = 18.947.368,42… (tidak dibulatkan ke ribuan)
    assertEquals(
        bd("18947368.42"), ScoringCalculator.plafonTertinggi(bd("1000000.00"), 36, bd("2.5")));
    assertEquals(bd("12000000.00"), ScoringCalculator.plafonTertinggi(bd("1000000.00"), 12, bd("0")));
    assertNull(ScoringCalculator.plafonTertinggi(bd("1000000.00"), null, bd("2.8")));
  }

  @Test
  void skalaRasioAgunan() {
    List<BigDecimal> a = PARAM.ambangRasioAgunan();
    assertEquals(1, ScoringCalculator.skalaKurangDari(bd("0.79"), a));
    assertEquals(2, ScoringCalculator.skalaKurangDari(bd("0.80"), a));
    assertEquals(3, ScoringCalculator.skalaKurangDari(bd("0.90"), a));
    assertEquals(4, ScoringCalculator.skalaKurangDari(bd("1.00"), a));
    assertEquals(4, ScoringCalculator.skalaKurangDari(bd("1.24"), a));
    assertEquals(5, ScoringCalculator.skalaKurangDari(bd("1.25"), a));
  }

  @Test
  void inputKosongTidakError() {
    ScoringHasil h = calculator.hitung(null, PARAM);
    assertNotNull(h);
    assertEquals(bd("0.00"), h.nilaiAgunan().hargaRataRata());
    assertNull(h.konsumsi().usulanPlafon());
    assertNull(h.capacity().skor());
    assertEquals(bd("0.00"), h.character().skor());
    assertFalse(h.character().lengkap());
    assertNull(h.collateralDetail().rasioAgunan());
    assertNull(h.rekap().totalSkor());
    assertNull(h.rekap().kesimpulan());
    assertFalse(h.rekap().lengkap());
  }
}
