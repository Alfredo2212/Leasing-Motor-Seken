package com.motokredit.scoring.service;

import static com.motokredit.scoring.service.ScoringTestData.bd;
import static com.motokredit.scoring.service.ScoringTestData.budiman;
import static com.motokredit.scoring.service.ScoringTestData.konsumsiBudiman;
import static com.motokredit.scoring.service.ScoringTestData.pemohon;
import static com.motokredit.scoring.service.ScoringTestData.pemohonBudiman;
import static com.motokredit.scoring.service.ScoringTestData.pos;
import static com.motokredit.scoring.service.ScoringTestData.skala;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.scoring.model.JenisPemohon;
import com.motokredit.scoring.model.KepemilikanAgunan;
import com.motokredit.scoring.model.KolomBobot;
import com.motokredit.scoring.model.ScoringInput;
import com.motokredit.scoring.model.ScoringInput.DataPemohonInput;
import com.motokredit.scoring.model.ScoringInput.KeuanganInput;
import com.motokredit.scoring.model.ScoringInput.KeuanganTahunInput;
import com.motokredit.scoring.model.ScoringInput.KonsumsiInput;
import com.motokredit.scoring.model.ScoringInput.NilaiAgunanInput;
import com.motokredit.scoring.model.ScoringParameterData;
import com.motokredit.scoring.model.ScoringParameterData.BobotAspek;
import com.motokredit.scoring.model.ScoringParameterData.BobotRekap;
import com.motokredit.scoring.model.ScoringParameterData.IndikatorParameter;
import com.motokredit.scoring.model.ScoringParameterData.JenisAgunanParameter;
import com.motokredit.scoring.model.ScoringParameterDefaults;
import com.motokredit.scoring.model.ScoringPesan;
import com.motokredit.scoring.model.SeverityPesan;
import com.motokredit.scoring.model.SkemaKredit;
import com.motokredit.scoring.model.TipeIndikator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ScoringValidatorTest {

  private static final ScoringParameterData PARAM = ScoringParameterDefaults.create();

  private final ScoringCalculator calculator = new ScoringCalculator();
  private final ScoringValidator validator = new ScoringValidator();

  // ---------------------------------------------------------------- Draft

  @Test
  void draft_hanyaNamaWajib() {
    ScoringInput hanyaNama =
        new ScoringInput(
            new DataPemohonInput("Budiman", null, null, null, null, null, null, null),
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null);
    assertTrue(validator.validasiDraft(hanyaNama, PARAM).isEmpty());

    List<ScoringPesan> tanpaNama = validator.validasiDraft(null, PARAM);
    assertEquals(1, tanpaNama.size());
    assertEquals(ScoringValidator.MSG_NAMA_WAJIB, tanpaNama.get(0).pesan());
    assertEquals("dataPemohon.namaPemohon", tanpaNama.get(0).field());
  }

  @Test
  void draft_nilaiTerisiDiLuarRentangDitolak() {
    ScoringInput in =
        ScoringTestData.withCharacter(
            ScoringTestData.withKonsumsi(
                ScoringTestData.withAgunan(budiman(false), agunanTahun(1990)),
                new KonsumsiInput(
                    List.of(pos("Gaji", "-1")), List.of(), null, 300, null, false, null)),
            skala(3, 7, 4));
    List<ScoringPesan> pesan = validator.validasiDraft(in, PARAM);

    assertTrue(hasField(pesan, "nilaiAgunan.tahunPembuatan"));
    assertTrue(hasField(pesan, "konsumsi.penghasilan[0].jumlah"));
    assertTrue(hasField(pesan, "konsumsi.jangkaWaktuBulan"));
    assertTrue(hasField(pesan, "character[1].skala"));
    assertTrue(ScoringValidator.adaBlocking(pesan));
  }

  @Test
  void draft_jenisAgunanTidakDikenalDitolak() {
    ScoringInput in =
        ScoringTestData.withPemohon(
            budiman(false),
            pemohon(
                pemohonBudiman(),
                JenisPemohon.PERORANGAN,
                "Emas",
                KepemilikanAgunan.MILIK_PEMOHON,
                SkemaKredit.NON_KTA));
    assertTrue(hasField(validator.validasiDraft(in, PARAM), "dataPemohon.jenisAgunan"));
  }

  // ---------------------------------------------------------------- Final

  @Test
  void final_sampelExcelLolos() {
    List<ScoringPesan> pesan = finalPesan(budiman(true));
    assertTrue(pesan.isEmpty(), pesan.toString());
  }

  @Test
  void final_saldoNegatifDitolak() {
    ScoringInput in =
        ScoringTestData.withKonsumsi(
            budiman(false),
            new KonsumsiInput(
                List.of(pos("Gaji", "10000000")),
                List.of(pos("Biaya", "12000000")),
                null,
                null,
                null,
                false,
                null));
    List<ScoringPesan> pesan = finalPesan(in);

    assertTrue(hasBlocking(pesan, ScoringValidator.MSG_SALDO_NEGATIF));
    assertTrue(hasBlocking(pesan, ScoringValidator.MSG_USULAN_NOL));
  }

  @Test
  void final_skalaKosongBerbobotDitolak() {
    ScoringInput in = ScoringTestData.withCharacter(budiman(true), skala(3, null, 4));
    List<ScoringPesan> pesan = finalPesan(in);

    assertEquals(1, pesan.size(), pesan.toString());
    assertEquals(SeverityPesan.BLOCKING, pesan.get(0).severity());
    assertEquals("character[1].skala", pesan.get(0).field());
    assertEquals("Character: skala \"Kejujuran/Terbuka\" belum diisi", pesan.get(0).pesan());
  }

  @Test
  void final_skalaKosongBobotNolTidakDitolak() {
    // Perorangan: Manajemen SDM berbobot 0 dan sampel tidak mengisi skalanya.
    assertFalse(hasField(finalPesan(budiman(true)), "capacity[0].skala"));
  }

  @Test
  void final_rasioTidakDapatDihitungBerbobotDitolak() {
    KeuanganInput keuangan =
        new KeuanganInput(
            2025,
            new KeuanganTahunInput(bd("120"), bd("0"), bd("90"), bd("10"), bd("50"), bd("50")),
            new KeuanganTahunInput(bd("100"), bd("100"), bd("80"), bd("10"), bd("40"), bd("40")));
    ScoringInput badanUsaha =
        ScoringTestData.withCapacity(
            ScoringTestData.withPemohon(
                budiman(true),
                pemohon(
                    pemohonBudiman(),
                    JenisPemohon.BADAN_USAHA,
                    "BPKB",
                    KepemilikanAgunan.MILIK_PEMOHON,
                    SkemaKredit.NON_KTA)),
            keuangan,
            skala(4, 4));
    List<ScoringPesan> pesan = finalPesan(badanUsaha);
    assertEquals(1, pesan.size(), pesan.toString());
    assertEquals(
        "Capacity: Net Profit Margin tidak dapat dihitung (pembagi bernilai 0)",
        pesan.get(0).pesan());
    assertTrue(pesan.get(0).isBlocking());

    // Perorangan: NPM berbobot 0 → tidak menghalangi Finalkan.
    ScoringInput perorangan =
        ScoringTestData.withCapacity(budiman(true), keuangan, skala(null, 3));
    assertTrue(finalPesan(perorangan).isEmpty());
  }

  @Test
  void final_dataKeuanganKosongBerbobotDitolak() {
    ScoringInput badanUsaha =
        ScoringTestData.withCapacity(
            ScoringTestData.withPemohon(
                budiman(true),
                pemohon(
                    pemohonBudiman(),
                    JenisPemohon.BADAN_USAHA,
                    "BPKB",
                    KepemilikanAgunan.MILIK_PEMOHON,
                    SkemaKredit.NON_KTA)),
            null,
            skala(4, 4));
    List<ScoringPesan> pesan = finalPesan(badanUsaha);
    assertTrue(hasBlocking(pesan, "Capacity: data untuk Pertumbuhan aset belum lengkap"));
    assertTrue(hasBlocking(pesan, "Capacity: data untuk DSCR belum lengkap"));
    assertTrue(hasField(pesan, "keuangan.tahunData"));
  }

  @Test
  void final_usulanMelebihiPlafonHanyaPeringatan() {
    ScoringInput in =
        ScoringTestData.withKonsumsi(budiman(true), konsumsiBudiman(true, bd("25000000")));
    List<ScoringPesan> pesan = finalPesan(in);

    assertEquals(1, pesan.size(), pesan.toString());
    assertEquals(SeverityPesan.WARNING, pesan.get(0).severity());
    assertEquals(ScoringValidator.MSG_USULAN_MELEBIHI, pesan.get(0).pesan());
    assertFalse(ScoringValidator.adaBlocking(pesan));
  }

  @Test
  void final_sumberHargaWajibKecualiTanpaAgunan() {
    ScoringInput tanpaSumber =
        ScoringTestData.withAgunan(
            budiman(true),
            ScoringTestData.agunanDenganSumber(ScoringTestData.agunanBudiman(), List.of()));
    List<ScoringPesan> pesan = finalPesan(tanpaSumber);
    assertTrue(hasBlocking(pesan, ScoringValidator.MSG_SUMBER_HARGA));
    // Rasio agunan tidak diberi pesan ganda; penyebabnya sudah dilaporkan.
    assertEquals(1, pesan.size(), pesan.toString());

    ScoringInput tanpaAgunan =
        ScoringTestData.withAgunan(
            ScoringTestData.withPemohon(
                budiman(true),
                pemohon(
                    pemohonBudiman(),
                    JenisPemohon.PERORANGAN,
                    "Tanpa Agunan",
                    KepemilikanAgunan.MILIK_PEMOHON,
                    SkemaKredit.NON_KTA)),
            null);
    assertTrue(finalPesan(tanpaAgunan).isEmpty(), finalPesan(tanpaAgunan).toString());
  }

  @Test
  void final_dataPemohonDanAgunanWajib() {
    ScoringInput in =
        new ScoringInput(
            new DataPemohonInput("Budiman", null, null, null, null, null, null, null),
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null);
    List<ScoringPesan> pesan = finalPesan(in);
    for (String field :
        List.of(
            "dataPemohon.pekerjaan",
            "dataPemohon.jenisPemohon",
            "dataPemohon.nominalPermohonan",
            "dataPemohon.jenisAgunan",
            "dataPemohon.kepemilikanAgunan",
            "dataPemohon.skemaKredit",
            "nilaiAgunan.namaAgunan",
            "nilaiAgunan.merek",
            "nilaiAgunan.tahunPembuatan",
            "nilaiAgunan.sumberHarga",
            "konsumsi.usulanPlafon")) {
      assertTrue(hasField(pesan, field), field);
    }
    assertFalse(hasField(pesan, "nilaiAgunan.peruntukan"));
  }

  // ---------------------------------------------------------------- Parameter

  @Test
  void parameter_defaultValid() {
    assertTrue(validator.validasiParameter(PARAM).isEmpty());
  }

  @Test
  void parameter_totalBobotBukan100Ditolak() {
    List<IndikatorParameter> character =
        List.of(
            tunggal("A", "40"),
            tunggal("B", "20"),
            tunggal("C", "30"));
    List<ScoringPesan> pesan = validator.validasiParameter(withCharacter(character));
    assertEquals(1, pesan.size(), pesan.toString());
    assertEquals(ScoringValidator.MSG_TOTAL_BOBOT + " (Character)", pesan.get(0).pesan());
  }

  @Test
  void parameter_totalBobotNolDiterima() {
    List<IndikatorParameter> character = List.of(tunggal("A", "0"), tunggal("B", "0"));
    assertTrue(validator.validasiParameter(withCharacter(character)).isEmpty());
  }

  @Test
  void parameter_totalRekapBukan100Ditolak() {
    BobotRekap asal = PARAM.bobotRekap();
    BobotRekap rekap =
        new BobotRekap(
            new BobotAspek(bd("40"), bd("20"), bd("20"), bd("10"), bd("0")),
            asal.ktaNonPengusaha(),
            asal.nonKtaPengusaha(),
            asal.nonKtaNonPengusaha());
    ScoringParameterData p =
        new ScoringParameterData(
            PARAM.character(),
            PARAM.capacity(),
            PARAM.capital(),
            PARAM.condition(),
            PARAM.collateral(),
            PARAM.ambangCapacity(),
            PARAM.ambangRasioAgunan(),
            PARAM.jenisAgunan(),
            rekap,
            PARAM.batasAtasKategori(),
            PARAM.minimumCollateral(),
            PARAM.faktorPengurangPihakLainPersen(),
            PARAM.defaultInput());
    List<ScoringPesan> pesan = validator.validasiParameter(p);
    assertEquals(1, pesan.size(), pesan.toString());
    assertEquals(
        ScoringValidator.MSG_TOTAL_BOBOT_REKAP + " (KTA – Pengusaha)", pesan.get(0).pesan());
  }

  @Test
  void parameter_ambangTidakNaikDanNamaGandaDitolak() {
    List<JenisAgunanParameter> jenis = new ArrayList<>(PARAM.jenisAgunan());
    jenis.add(new JenisAgunanParameter(" bpkb ", 3));
    ScoringParameterData p =
        new ScoringParameterData(
            PARAM.character(),
            PARAM.capacity(),
            PARAM.capital(),
            PARAM.condition(),
            PARAM.collateral(),
            new ScoringParameterData.AmbangCapacity(
                List.of(bd("2"), bd("5"), bd("5"), bd("15")),
                PARAM.ambangCapacity().npmPersen(),
                PARAM.ambangCapacity().iscr(),
                PARAM.ambangCapacity().dscr()),
            List.of(bd("0.9"), bd("0.8"), bd("1"), bd("1.25")),
            jenis,
            PARAM.bobotRekap(),
            PARAM.batasAtasKategori(),
            PARAM.minimumCollateral(),
            PARAM.faktorPengurangPihakLainPersen(),
            PARAM.defaultInput());
    List<ScoringPesan> pesan = validator.validasiParameter(p);

    assertTrue(hasField(pesan, "ambangCapacity.pertumbuhanAsetPersen"));
    assertTrue(hasField(pesan, "ambangRasioAgunan"));
    assertTrue(hasBlocking(pesan, "Nama jenis agunan \"bpkb\" ganda"));
    assertEquals(3, pesan.size(), pesan.toString());
  }

  @Test
  void parameter_tipeTidakBerlakuDitolak() {
    List<IndikatorParameter> character =
        List.of(
            new IndikatorParameter(
                "NPM", TipeIndikator.NPM, Map.of(KolomBobot.TUNGGAL, bd("100"))));
    List<ScoringPesan> pesan = validator.validasiParameter(withCharacter(character));
    assertEquals(1, pesan.size(), pesan.toString());
    assertEquals("character[0].tipe", pesan.get(0).field());
  }

  // ---------------------------------------------------------------- util

  private List<ScoringPesan> finalPesan(ScoringInput in) {
    return validator.validasiFinal(in, PARAM, calculator.hitung(in, PARAM));
  }

  private static NilaiAgunanInput agunanTahun(int tahun) {
    NilaiAgunanInput na = ScoringTestData.agunanBudiman();
    return new NilaiAgunanInput(
        na.namaAgunan(),
        na.merek(),
        tahun,
        na.peruntukan(),
        na.sumberHarga(),
        na.faktorPengurang(),
        na.faktorPenambah(),
        na.nilaiLikuidasiPersen());
  }

  private static IndikatorParameter tunggal(String label, String bobot) {
    return new IndikatorParameter(
        label, TipeIndikator.MANUAL, Map.of(KolomBobot.TUNGGAL, bd(bobot)));
  }

  private static ScoringParameterData withCharacter(List<IndikatorParameter> character) {
    return new ScoringParameterData(
        character,
        PARAM.capacity(),
        PARAM.capital(),
        PARAM.condition(),
        PARAM.collateral(),
        PARAM.ambangCapacity(),
        PARAM.ambangRasioAgunan(),
        PARAM.jenisAgunan(),
        PARAM.bobotRekap(),
        PARAM.batasAtasKategori(),
        PARAM.minimumCollateral(),
        PARAM.faktorPengurangPihakLainPersen(),
        PARAM.defaultInput());
  }

  private static boolean hasField(List<ScoringPesan> pesan, String field) {
    return pesan.stream().anyMatch(p -> field.equals(p.field()));
  }

  private static boolean hasBlocking(List<ScoringPesan> pesan, String text) {
    return pesan.stream().anyMatch(p -> p.isBlocking() && text.equals(p.pesan()));
  }
}
