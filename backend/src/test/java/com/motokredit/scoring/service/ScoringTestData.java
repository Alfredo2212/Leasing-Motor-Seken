package com.motokredit.scoring.service;

import com.motokredit.scoring.model.JenisKredit;
import com.motokredit.scoring.model.JenisPemohon;
import com.motokredit.scoring.model.KepemilikanAgunan;
import com.motokredit.scoring.model.Pekerjaan;
import com.motokredit.scoring.model.ScoringInput;
import com.motokredit.scoring.model.ScoringInput.DataPemohonInput;
import com.motokredit.scoring.model.ScoringInput.FaktorInput;
import com.motokredit.scoring.model.ScoringInput.IndikatorInput;
import com.motokredit.scoring.model.ScoringInput.KeuanganInput;
import com.motokredit.scoring.model.ScoringInput.KonsumsiInput;
import com.motokredit.scoring.model.ScoringInput.NilaiAgunanInput;
import com.motokredit.scoring.model.ScoringInput.PosDanaInput;
import com.motokredit.scoring.model.ScoringInput.SumberHargaInput;
import com.motokredit.scoring.model.SkemaKredit;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Sampel referensi dari Excel "Zpro-Kredit Scoring" (Budiman). */
final class ScoringTestData {

  static final String USULAN_EXCEL = "21531100.48";

  private ScoringTestData() {}

  static ScoringInput budiman(boolean paksaUsulanExcel) {
    return new ScoringInput(
        pemohonBudiman(),
        agunanBudiman(),
        konsumsiBudiman(paksaUsulanExcel, paksaUsulanExcel ? bd(USULAN_EXCEL) : null),
        null,
        skala(3, 4, 4),
        skala(null, 3),
        List.of(),
        skala(null, null, null, 1, null),
        List.of());
  }

  static DataPemohonInput pemohonBudiman() {
    return new DataPemohonInput(
        "Budiman",
        Pekerjaan.NON_PENGUSAHA,
        JenisPemohon.PERORANGAN,
        JenisKredit.KONSUMSI,
        bd("13000000"),
        "BPKB",
        KepemilikanAgunan.MILIK_PEMOHON,
        SkemaKredit.NON_KTA);
  }

  static NilaiAgunanInput agunanBudiman() {
    return new NilaiAgunanInput(
        "Sepeda motor",
        "Honda",
        2020,
        "Transportasi",
        List.of(
            sumber("Dealer A", "20000000"),
            sumber("Dealer B", "21000000"),
            sumber("Internet", "22000000")),
        List.of(faktor("3"), faktor("1"), faktor("3"), faktor("3")),
        List.of(faktor("3"), faktor("1"), faktor("1"), faktor("3"), faktor("3")),
        null);
  }

  /** Persen, jangka dan bunga null → default parameter (30%, 24 bulan, 2.8%). */
  static KonsumsiInput konsumsiBudiman(boolean override, BigDecimal usulan) {
    return new KonsumsiInput(
        List.of(pos("Gaji", "15000000")),
        List.of(pos("Biaya hidup", "10000000")),
        null,
        null,
        null,
        override,
        usulan);
  }

  static ScoringInput withPemohon(ScoringInput in, DataPemohonInput p) {
    return new ScoringInput(
        p,
        in.nilaiAgunan(),
        in.konsumsi(),
        in.keuangan(),
        in.character(),
        in.capacity(),
        in.capital(),
        in.condition(),
        in.collateral());
  }

  static ScoringInput withAgunan(ScoringInput in, NilaiAgunanInput na) {
    return new ScoringInput(
        in.dataPemohon(),
        na,
        in.konsumsi(),
        in.keuangan(),
        in.character(),
        in.capacity(),
        in.capital(),
        in.condition(),
        in.collateral());
  }

  static ScoringInput withKonsumsi(ScoringInput in, KonsumsiInput k) {
    return new ScoringInput(
        in.dataPemohon(),
        in.nilaiAgunan(),
        k,
        in.keuangan(),
        in.character(),
        in.capacity(),
        in.capital(),
        in.condition(),
        in.collateral());
  }

  static ScoringInput withCharacter(ScoringInput in, List<IndikatorInput> character) {
    return new ScoringInput(
        in.dataPemohon(),
        in.nilaiAgunan(),
        in.konsumsi(),
        in.keuangan(),
        character,
        in.capacity(),
        in.capital(),
        in.condition(),
        in.collateral());
  }

  static ScoringInput withCapacity(
      ScoringInput in, KeuanganInput keuangan, List<IndikatorInput> capacity) {
    return new ScoringInput(
        in.dataPemohon(),
        in.nilaiAgunan(),
        in.konsumsi(),
        keuangan,
        in.character(),
        capacity,
        in.capital(),
        in.condition(),
        in.collateral());
  }

  static DataPemohonInput pemohon(
      DataPemohonInput p,
      JenisPemohon jenisPemohon,
      String jenisAgunan,
      KepemilikanAgunan kepemilikan,
      SkemaKredit skema) {
    return new DataPemohonInput(
        p.namaPemohon(),
        p.pekerjaan(),
        jenisPemohon,
        p.jenisKredit(),
        p.nominalPermohonan(),
        jenisAgunan,
        kepemilikan,
        skema);
  }

  static NilaiAgunanInput agunanDenganSumber(NilaiAgunanInput na, List<SumberHargaInput> sumber) {
    return new NilaiAgunanInput(
        na.namaAgunan(),
        na.merek(),
        na.tahunPembuatan(),
        na.peruntukan(),
        sumber,
        na.faktorPengurang(),
        na.faktorPenambah(),
        na.nilaiLikuidasiPersen());
  }

  static List<IndikatorInput> skala(Integer... values) {
    List<IndikatorInput> out = new ArrayList<>();
    for (Integer v : values) {
      out.add(new IndikatorInput(v, null));
    }
    return out;
  }

  static SumberHargaInput sumber(String nama, String harga) {
    return new SumberHargaInput(nama, harga == null ? null : bd(harga));
  }

  static FaktorInput faktor(String persen) {
    return new FaktorInput("Faktor", null, bd(persen));
  }

  static PosDanaInput pos(String label, String jumlah) {
    return new PosDanaInput(label, bd(jumlah));
  }

  static BigDecimal bd(String v) {
    return new BigDecimal(v);
  }
}
