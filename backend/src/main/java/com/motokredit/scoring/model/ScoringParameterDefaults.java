package com.motokredit.scoring.model;

import com.motokredit.scoring.model.ScoringParameterData.AmbangCapacity;
import com.motokredit.scoring.model.ScoringParameterData.BobotAspek;
import com.motokredit.scoring.model.ScoringParameterData.BobotRekap;
import com.motokredit.scoring.model.ScoringParameterData.DefaultInput;
import com.motokredit.scoring.model.ScoringParameterData.IndikatorParameter;
import com.motokredit.scoring.model.ScoringParameterData.JenisAgunanParameter;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Nilai bawaan Parameter Scoring. Harus identik dengan seed jsonb di migrasi
 * {@code V158__scoring_kredit.sql} (dijaga oleh test).
 */
public final class ScoringParameterDefaults {

  private ScoringParameterDefaults() {}

  public static ScoringParameterData create() {
    return new ScoringParameterData(
        List.of(
            tunggal("Kelengkapan Data Kredit", TipeIndikator.MANUAL, "40"),
            tunggal("Kejujuran/Terbuka", TipeIndikator.MANUAL, "20"),
            tunggal("Ketepatan pembayaran angsuran kredit", TipeIndikator.MANUAL, "40")),
        List.of(
            capacity("Manajemen SDM", TipeIndikator.MANUAL, "0", "20"),
            capacity("Kemampuan pengelolaan/pelaksanaan tugas", TipeIndikator.MANUAL, "100", "20"),
            capacity("Pertumbuhan aset", TipeIndikator.PERTUMBUHAN_ASET, "0", "10"),
            capacity("Net Profit Margin", TipeIndikator.NPM, "0", "10"),
            capacity("ISCR", TipeIndikator.ISCR, "0", "10"),
            capacity("DSCR", TipeIndikator.DSCR, "0", "30")),
        List.of(
            pekerjaan("Tahun Kendaraan", "40", "0"),
            pekerjaan("DP / Taksasi", "60", "0")),
        List.of(
            pekerjaan("Pertumbuhan omzet / Kestabilan penjualan", "30", "0"),
            pekerjaan("Faktor konsumen", "20", "0"),
            pekerjaan("Kesinambungan pasokan", "10", "0"),
            pekerjaan("Kecakapan dalam berusaha/bekerja", "30", "100"),
            pekerjaan("Faktor eksternal", "10", "0")),
        List.of(
            tunggal("Jenis Agunan", TipeIndikator.JENIS_AGUNAN, "10"),
            tunggal("Nilai Agunan terhadap Plafon Kredit", TipeIndikator.RASIO_AGUNAN, "90")),
        new AmbangCapacity(
            bds("2", "5", "10", "15"),
            bds("0.5", "1", "2", "5"),
            bds("1", "1.5", "1.8", "2"),
            bds("1", "1.2", "1.5", "2")),
        bds("0.8", "0.9", "1", "1.25"),
        List.of(
            new JenisAgunanParameter("Tanpa Agunan", 1),
            new JenisAgunanParameter("Girik", 2),
            new JenisAgunanParameter("BPKB", 3),
            new JenisAgunanParameter("SHM", 4),
            new JenisAgunanParameter("SHGB", 5),
            new JenisAgunanParameter("Tabungan", 5),
            new JenisAgunanParameter("Deposito", 5)),
        new BobotRekap(
            rekap("40", "20", "20", "20", "0"),
            rekap("50", "30", "0", "20", "0"),
            rekap("20", "20", "20", "20", "20"),
            rekap("30", "30", "0", "20", "20")),
        bds("2", "3", "3.8", "4.8", "5"),
        new BigDecimal("3"),
        new BigDecimal("10"),
        new DefaultInput(new BigDecimal("70"), new BigDecimal("30"), 24, new BigDecimal("2.8")));
  }

  private static IndikatorParameter tunggal(String label, TipeIndikator tipe, String bobot) {
    return new IndikatorParameter(label, tipe, Map.of(KolomBobot.TUNGGAL, new BigDecimal(bobot)));
  }

  private static IndikatorParameter capacity(
      String label, TipeIndikator tipe, String perorangan, String badanUsaha) {
    return new IndikatorParameter(
        label,
        tipe,
        Map.of(
            KolomBobot.PERORANGAN, new BigDecimal(perorangan),
            KolomBobot.BADAN_USAHA, new BigDecimal(badanUsaha)));
  }

  private static IndikatorParameter pekerjaan(String label, String pengusaha, String nonPengusaha) {
    return new IndikatorParameter(
        label,
        TipeIndikator.MANUAL,
        Map.of(
            KolomBobot.PENGUSAHA, new BigDecimal(pengusaha),
            KolomBobot.NON_PENGUSAHA, new BigDecimal(nonPengusaha)));
  }

  private static BobotAspek rekap(
      String character, String capacity, String capital, String condition, String collateral) {
    return new BobotAspek(
        new BigDecimal(character),
        new BigDecimal(capacity),
        new BigDecimal(capital),
        new BigDecimal(condition),
        new BigDecimal(collateral));
  }

  private static List<BigDecimal> bds(String... values) {
    return Arrays.stream(values).map(BigDecimal::new).toList();
  }
}
