package com.motokredit.scoring.service;

import com.motokredit.scoring.model.Aspek5C;
import com.motokredit.scoring.model.KolomBobot;
import com.motokredit.scoring.model.ScoringHasil;
import com.motokredit.scoring.model.ScoringHasil.AspekHasil;
import com.motokredit.scoring.model.ScoringHasil.IndikatorHasil;
import com.motokredit.scoring.model.ScoringInput;
import com.motokredit.scoring.model.ScoringInput.DataPemohonInput;
import com.motokredit.scoring.model.ScoringInput.FaktorInput;
import com.motokredit.scoring.model.ScoringInput.IndikatorInput;
import com.motokredit.scoring.model.ScoringInput.KeuanganInput;
import com.motokredit.scoring.model.ScoringInput.KeuanganTahunInput;
import com.motokredit.scoring.model.ScoringInput.KonsumsiInput;
import com.motokredit.scoring.model.ScoringInput.NilaiAgunanInput;
import com.motokredit.scoring.model.ScoringInput.PosDanaInput;
import com.motokredit.scoring.model.ScoringInput.SumberHargaInput;
import com.motokredit.scoring.model.ScoringParameterData;
import com.motokredit.scoring.model.ScoringParameterData.AmbangCapacity;
import com.motokredit.scoring.model.ScoringParameterData.BobotAspek;
import com.motokredit.scoring.model.ScoringParameterData.BobotRekap;
import com.motokredit.scoring.model.ScoringParameterData.DefaultInput;
import com.motokredit.scoring.model.ScoringParameterData.IndikatorParameter;
import com.motokredit.scoring.model.ScoringParameterData.JenisAgunanParameter;
import com.motokredit.scoring.model.ScoringPesan;
import com.motokredit.scoring.model.StatusRasio;
import com.motokredit.scoring.model.TipeIndikator;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Validasi Scoring Kredit.
 *
 * <ul>
 *   <li>{@link #validasiDraft}: Simpan Draft — hanya Nama Pemohon wajib, tetapi nilai yang sudah
 *       diisi harus valid.
 *   <li>{@link #validasiFinal}: Finalkan dan pesan live {@code /hitung} — draft + kelengkapan +
 *       aturan bisnis + peringatan.
 *   <li>{@link #validasiParameter}: Simpan Parameter Scoring (semua BLOCKING).
 * </ul>
 */
@Component
public class ScoringValidator {

  public static final String MSG_NAMA_WAJIB = "Nama pemohon wajib diisi";
  public static final String MSG_SALDO_NEGATIF =
      "Saldo dana negatif, pengeluaran melebihi penghasilan";
  public static final String MSG_USULAN_NOL = "Usulan plafon kredit harus lebih dari 0";
  public static final String MSG_USULAN_MELEBIHI =
      "Usulan plafon melebihi plafon kredit tertinggi";
  public static final String MSG_SUMBER_HARGA =
      "Minimal satu sumber harga pasar dengan harga lebih dari 0 wajib diisi";
  public static final String MSG_TOTAL_BOBOT = "Total bobot harus 100%";
  public static final String MSG_TOTAL_BOBOT_REKAP = "Total bobot Rekap harus 100%";

  static final int MAKS_NAMA = 160;
  static final int TAHUN_AGUNAN_MIN = 2000;
  static final int TAHUN_AGUNAN_MAKS = 2500;
  static final int TAHUN_DATA_MIN = 1900;
  static final int TAHUN_DATA_MAKS = 2500;
  static final int JANGKA_MIN = 1;
  static final int JANGKA_MAKS = 240;
  static final int MAKS_JENIS_AGUNAN = 15;

  private static final BigDecimal SERATUS = new BigDecimal("100");
  private static final BigDecimal SKOR_MAKS = new BigDecimal("5");

  public static boolean adaBlocking(List<ScoringPesan> pesan) {
    return pesan.stream().anyMatch(ScoringPesan::isBlocking);
  }

  // ================================================================ Draft

  public List<ScoringPesan> validasiDraft(ScoringInput input, ScoringParameterData param) {
    List<ScoringPesan> out = new ArrayList<>();
    ScoringInput in = input == null ? kosong() : input;
    DataPemohonInput p = pemohon(in);

    if (kosong(p.namaPemohon())) {
      out.add(ScoringPesan.blocking("dataPemohon.namaPemohon", MSG_NAMA_WAJIB));
    } else if (p.namaPemohon().trim().length() > MAKS_NAMA) {
      out.add(
          ScoringPesan.blocking(
              "dataPemohon.namaPemohon", "Nama pemohon maksimal " + MAKS_NAMA + " karakter"));
    }
    if (p.nominalPermohonan() != null && p.nominalPermohonan().signum() <= 0) {
      out.add(
          ScoringPesan.blocking(
              "dataPemohon.nominalPermohonan", "Nominal permohonan harus lebih dari 0"));
    }
    if (!kosong(p.jenisAgunan())
        && ScoringCalculator.cariJenisAgunan(p.jenisAgunan(), param) == null) {
      out.add(
          ScoringPesan.blocking(
              "dataPemohon.jenisAgunan",
              "Jenis agunan \"" + p.jenisAgunan().trim() + "\" tidak ada di Parameter Scoring"));
    }

    draftNilaiAgunan(in.nilaiAgunan(), out);
    draftKonsumsi(in.konsumsi(), out);
    draftKeuangan(in.keuangan(), out);
    for (Aspek5C aspek : Aspek5C.values()) {
      draftIndikator(aspek, in, param, out);
    }
    return out;
  }

  private static void draftNilaiAgunan(NilaiAgunanInput na, List<ScoringPesan> out) {
    if (na == null) {
      return;
    }
    if (na.tahunPembuatan() != null
        && (na.tahunPembuatan() < TAHUN_AGUNAN_MIN || na.tahunPembuatan() > TAHUN_AGUNAN_MAKS)) {
      out.add(
          ScoringPesan.blocking(
              "nilaiAgunan.tahunPembuatan",
              "Tahun pembuatan harus antara " + TAHUN_AGUNAN_MIN + " dan " + TAHUN_AGUNAN_MAKS));
    }
    List<SumberHargaInput> sumber = daftar(na.sumberHarga());
    if (sumber.size() > ScoringInput.MAKS_SUMBER_HARGA) {
      out.add(
          ScoringPesan.blocking(
              "nilaiAgunan.sumberHarga",
              "Sumber harga maksimal " + ScoringInput.MAKS_SUMBER_HARGA + " baris"));
    }
    for (int i = 0; i < sumber.size(); i++) {
      SumberHargaInput s = sumber.get(i);
      if (s != null && negatif(s.harga())) {
        out.add(
            ScoringPesan.blocking(
                "nilaiAgunan.sumberHarga[" + i + "].harga",
                "Harga sumber ke-" + (i + 1) + " tidak boleh negatif"));
      }
    }
    draftFaktor("nilaiAgunan.faktorPengurang", "faktor pengurang", na.faktorPengurang(), out);
    draftFaktor("nilaiAgunan.faktorPenambah", "faktor penambah", na.faktorPenambah(), out);
    if (na.nilaiLikuidasiPersen() != null && !persenValid(na.nilaiLikuidasiPersen())) {
      out.add(
          ScoringPesan.blocking(
              "nilaiAgunan.nilaiLikuidasiPersen", "Nilai likuidasi harus antara 0% dan 100%"));
    }
  }

  private static void draftFaktor(
      String field, String nama, List<FaktorInput> rows, List<ScoringPesan> out) {
    List<FaktorInput> list = daftar(rows);
    if (list.size() > ScoringInput.MAKS_FAKTOR) {
      out.add(
          ScoringPesan.blocking(
              field, "Baris " + nama + " maksimal " + ScoringInput.MAKS_FAKTOR));
    }
    for (int i = 0; i < list.size(); i++) {
      FaktorInput f = list.get(i);
      if (f != null && f.persen() != null && !persenValid(f.persen())) {
        out.add(
            ScoringPesan.blocking(
                field + "[" + i + "].persen",
                "Persen " + nama + " ke-" + (i + 1) + " harus antara 0% dan 100%"));
      }
    }
  }

  private static void draftKonsumsi(KonsumsiInput k, List<ScoringPesan> out) {
    if (k == null) {
      return;
    }
    draftPosDana("konsumsi.penghasilan", "penghasilan", k.penghasilan(), out);
    draftPosDana("konsumsi.pengeluaran", "pengeluaran", k.pengeluaran(), out);
    if (k.danaTersediaPersen() != null && !persenValid(k.danaTersediaPersen())) {
      out.add(
          ScoringPesan.blocking(
              "konsumsi.danaTersediaPersen", "Dana tersedia harus antara 0% dan 100%"));
    }
    if (k.jangkaWaktuBulan() != null
        && (k.jangkaWaktuBulan() < JANGKA_MIN || k.jangkaWaktuBulan() > JANGKA_MAKS)) {
      out.add(
          ScoringPesan.blocking(
              "konsumsi.jangkaWaktuBulan",
              "Jangka waktu harus antara " + JANGKA_MIN + " dan " + JANGKA_MAKS + " bulan"));
    }
    if (k.sukuBungaFlatPerBulanPersen() != null
        && !persenValid(k.sukuBungaFlatPerBulanPersen())) {
      out.add(
          ScoringPesan.blocking(
              "konsumsi.sukuBungaFlatPerBulanPersen", "Suku bunga harus antara 0% dan 100%"));
    }
    if (k.usulanPlafonOverride() && negatif(k.usulanPlafon())) {
      out.add(
          ScoringPesan.blocking(
              "konsumsi.usulanPlafon", "Usulan plafon kredit tidak boleh negatif"));
    }
  }

  private static void draftPosDana(
      String field, String nama, List<PosDanaInput> rows, List<ScoringPesan> out) {
    List<PosDanaInput> list = daftar(rows);
    if (list.size() > ScoringInput.MAKS_POS_DANA) {
      out.add(
          ScoringPesan.blocking(
              field, "Baris " + nama + " maksimal " + ScoringInput.MAKS_POS_DANA));
    }
    for (int i = 0; i < list.size(); i++) {
      PosDanaInput pos = list.get(i);
      if (pos != null && negatif(pos.jumlah())) {
        out.add(
            ScoringPesan.blocking(
                field + "[" + i + "].jumlah",
                "Jumlah " + nama + " ke-" + (i + 1) + " tidak boleh negatif"));
      }
    }
  }

  private static void draftKeuangan(KeuanganInput k, List<ScoringPesan> out) {
    if (k == null) {
      return;
    }
    if (k.tahunData() != null
        && (k.tahunData() < TAHUN_DATA_MIN || k.tahunData() > TAHUN_DATA_MAKS)) {
      out.add(
          ScoringPesan.blocking(
              "keuangan.tahunData",
              "Tahun data keuangan harus antara " + TAHUN_DATA_MIN + " dan " + TAHUN_DATA_MAKS));
    }
    draftKeuanganTahun("keuangan.tahunIni", "tahun ini", k.tahunIni(), out);
    draftKeuanganTahun("keuangan.tahunLalu", "tahun lalu", k.tahunLalu(), out);
  }

  private static void draftKeuanganTahun(
      String field, String nama, KeuanganTahunInput t, List<ScoringPesan> out) {
    if (t == null) {
      return;
    }
    tidakNegatif(field + ".jumlahAset", "Jumlah aset " + nama, t.jumlahAset(), out);
    tidakNegatif(field + ".totalPendapatan", "Total pendapatan " + nama, t.totalPendapatan(), out);
    tidakNegatif(
        field + ".angsuranPokok12Bulan",
        "Angsuran pokok 12 bulan " + nama,
        t.angsuranPokok12Bulan(),
        out);
    tidakNegatif(
        field + ".kewajibanBunga12Bulan",
        "Kewajiban bunga 12 bulan " + nama,
        t.kewajibanBunga12Bulan(),
        out);
  }

  private static void draftIndikator(
      Aspek5C aspek, ScoringInput in, ScoringParameterData param, List<ScoringPesan> out) {
    List<IndikatorInput> inputs = in.indikator(aspek);
    List<IndikatorParameter> params = param.indikator(aspek);
    String prefix = kunci(aspek);
    if (inputs.size() > params.size()) {
      out.add(
          ScoringPesan.blocking(
              prefix, aspek.label() + ": jumlah indikator melebihi Parameter Scoring"));
    }
    for (int i = 0; i < inputs.size(); i++) {
      IndikatorInput ii = inputs.get(i);
      if (ii == null || ii.skala() == null) {
        continue;
      }
      if (ii.skala() < 1 || ii.skala() > 5) {
        String label = i < params.size() ? params.get(i).label() : "ke-" + (i + 1);
        out.add(
            ScoringPesan.blocking(
                prefix + "[" + i + "].skala",
                aspek.label() + ": skala \"" + label + "\" harus 1 sampai 5"));
      }
    }
  }

  // ================================================================ Final

  /**
   * Semua pesan untuk Finalkan (juga dipakai untuk tampilan live). {@code hasil} harus hasil
   * {@link ScoringCalculator#hitung} untuk input dan parameter yang sama.
   */
  public List<ScoringPesan> validasiFinal(
      ScoringInput input, ScoringParameterData param, ScoringHasil hasil) {
    List<ScoringPesan> out = validasiDraft(input, param);
    ScoringInput in = input == null ? kosong() : input;
    DataPemohonInput p = pemohon(in);

    wajib(p.pekerjaan(), "dataPemohon.pekerjaan", "Pekerjaan wajib dipilih", out);
    wajib(p.jenisPemohon(), "dataPemohon.jenisPemohon", "Jenis pemohon wajib dipilih", out);
    wajib(
        p.nominalPermohonan(),
        "dataPemohon.nominalPermohonan",
        "Nominal permohonan wajib diisi",
        out);
    if (kosong(p.jenisAgunan())) {
      out.add(ScoringPesan.blocking("dataPemohon.jenisAgunan", "Jenis agunan wajib dipilih"));
    }
    wajib(
        p.kepemilikanAgunan(),
        "dataPemohon.kepemilikanAgunan",
        "Kepemilikan agunan wajib dipilih",
        out);
    wajib(p.skemaKredit(), "dataPemohon.skemaKredit", "Skema kredit wajib dipilih", out);

    boolean tanpaAgunan = hasil.nilaiAgunan().tanpaAgunan();
    boolean sumberKosong = !tanpaAgunan && hasil.nilaiAgunan().jumlahSumberHarga() == 0;
    if (!tanpaAgunan) {
      NilaiAgunanInput na = in.nilaiAgunan();
      if (na == null || kosong(na.namaAgunan())) {
        out.add(ScoringPesan.blocking("nilaiAgunan.namaAgunan", "Nama agunan wajib diisi"));
      }
      if (na == null || kosong(na.merek())) {
        out.add(ScoringPesan.blocking("nilaiAgunan.merek", "Merek agunan wajib diisi"));
      }
      if (na == null || na.tahunPembuatan() == null) {
        out.add(
            ScoringPesan.blocking("nilaiAgunan.tahunPembuatan", "Tahun pembuatan wajib diisi"));
      }
      if (sumberKosong) {
        out.add(ScoringPesan.blocking("nilaiAgunan.sumberHarga", MSG_SUMBER_HARGA));
      }
    }
    if (hasil.nilaiAgunan().nilaiLikuidasi() == null) {
      out.add(
          ScoringPesan.blocking(
              "nilaiAgunan.nilaiLikuidasiPersen", "Persen nilai likuidasi wajib diisi"));
    }

    if (hasil.konsumsi().saldoDana().signum() < 0) {
      out.add(ScoringPesan.blocking("konsumsi.pengeluaran", MSG_SALDO_NEGATIF));
    }
    if (hasil.konsumsi().danaTersediaPersen() == null) {
      out.add(
          ScoringPesan.blocking("konsumsi.danaTersediaPersen", "Persen dana tersedia wajib diisi"));
    }
    if (hasil.konsumsi().jangkaWaktuBulan() == null) {
      out.add(ScoringPesan.blocking("konsumsi.jangkaWaktuBulan", "Jangka waktu wajib diisi"));
    }
    if (hasil.konsumsi().sukuBungaFlatPerBulanPersen() == null) {
      out.add(
          ScoringPesan.blocking(
              "konsumsi.sukuBungaFlatPerBulanPersen", "Suku bunga wajib diisi"));
    }
    BigDecimal usulan = hasil.konsumsi().usulanPlafon();
    boolean usulanTidakValid = usulan == null || usulan.signum() <= 0;
    if (usulanTidakValid) {
      out.add(ScoringPesan.blocking("konsumsi.usulanPlafon", MSG_USULAN_NOL));
    }

    // Prasyarat indikator otomatis Collateral sudah punya pesan sendiri di atas.
    boolean jenisAgunanBermasalah =
        kosong(p.jenisAgunan())
            || ScoringCalculator.cariJenisAgunan(p.jenisAgunan(), param) == null;
    boolean rasioAgunanBermasalah =
        usulanTidakValid || sumberKosong || hasil.nilaiAgunan().nilaiLikuidasi() == null;

    for (Aspek5C aspek : Aspek5C.values()) {
      finalIndikator(hasil.aspek(aspek), jenisAgunanBermasalah, rasioAgunanBermasalah, out);
    }
    if (butuhTahunData(hasil.capacity())
        && (in.keuangan() == null || in.keuangan().tahunData() == null)) {
      out.add(ScoringPesan.blocking("keuangan.tahunData", "Tahun data keuangan wajib diisi"));
    }

    if (hasil.konsumsi().usulanMelebihiPlafon()) {
      out.add(ScoringPesan.warning("konsumsi.usulanPlafon", MSG_USULAN_MELEBIHI));
    }
    return out;
  }

  private static void finalIndikator(
      AspekHasil aspek,
      boolean jenisAgunanBermasalah,
      boolean rasioAgunanBermasalah,
      List<ScoringPesan> out) {
    if (aspek.kolomBobot() == null) {
      return;
    }
    String prefix = kunci(aspek.aspek());
    String nama = aspek.aspek().label();
    List<IndikatorHasil> rows = aspek.indikator();
    for (int i = 0; i < rows.size(); i++) {
      IndikatorHasil r = rows.get(i);
      if (r.skala() != null || r.bobot() == null || r.bobot().signum() <= 0) {
        continue;
      }
      if (!r.tipe().isOtomatis()) {
        out.add(
            ScoringPesan.blocking(
                prefix + "[" + i + "].skala",
                nama + ": skala \"" + r.label() + "\" belum diisi"));
        continue;
      }
      if (r.tipe() == TipeIndikator.JENIS_AGUNAN && jenisAgunanBermasalah) {
        continue;
      }
      if (r.tipe() == TipeIndikator.RASIO_AGUNAN && rasioAgunanBermasalah) {
        continue;
      }
      String pesan =
          r.statusAcuan() == StatusRasio.TIDAK_DAPAT_DIHITUNG
              ? nama + ": " + r.label() + " tidak dapat dihitung (pembagi bernilai 0)"
              : nama + ": data untuk " + r.label() + " belum lengkap";
      out.add(ScoringPesan.blocking(fieldOtomatis(r.tipe(), prefix, i), pesan));
    }
  }

  private static String fieldOtomatis(TipeIndikator tipe, String prefix, int index) {
    return switch (tipe) {
      case PERTUMBUHAN_ASET, NPM, ISCR, DSCR -> "keuangan";
      default -> prefix + "[" + index + "]";
    };
  }

  private static boolean butuhTahunData(AspekHasil capacity) {
    for (IndikatorHasil r : capacity.indikator()) {
      if (r.tipe().isOtomatis() && r.bobot() != null && r.bobot().signum() > 0) {
        return true;
      }
    }
    return false;
  }

  // ================================================================ Parameter

  public List<ScoringPesan> validasiParameter(ScoringParameterData param) {
    List<ScoringPesan> out = new ArrayList<>();
    if (param == null) {
      out.add(ScoringPesan.blocking(null, "Parameter Scoring belum diisi"));
      return out;
    }
    for (Aspek5C aspek : Aspek5C.values()) {
      parameterAspek(aspek, param.indikator(aspek), out);
    }
    parameterAmbangCapacity(param.ambangCapacity(), out);
    ambangNaik(
        param.ambangRasioAgunan(),
        4,
        "ambangRasioAgunan",
        "Ambang rasio agunan harus 4 angka berurutan naik",
        out);
    parameterJenisAgunan(param.jenisAgunan(), out);
    parameterRekap(param.bobotRekap(), out);

    List<BigDecimal> batas = param.batasAtasKategori();
    if (!naik(batas, 5)
        || batas.get(0).signum() <= 0
        || batas.get(4).compareTo(SKOR_MAKS) > 0) {
      out.add(
          ScoringPesan.blocking(
              "batasAtasKategori",
              "Batas atas kategori harus 5 angka berurutan naik, lebih dari 0 dan paling besar 5"));
    }
    if (param.minimumCollateral() == null
        || param.minimumCollateral().signum() < 0
        || param.minimumCollateral().compareTo(SKOR_MAKS) > 0) {
      out.add(
          ScoringPesan.blocking("minimumCollateral", "Minimum Collateral harus antara 0 dan 5"));
    }
    if (!persenValid(param.faktorPengurangPihakLainPersen())) {
      out.add(
          ScoringPesan.blocking(
              "faktorPengurangPihakLainPersen",
              "Faktor pengurang agunan milik pihak lain harus antara 0% dan 100%"));
    }
    parameterDefaultInput(param.defaultInput(), out);
    return out;
  }

  private static void parameterAspek(
      Aspek5C aspek, List<IndikatorParameter> list, List<ScoringPesan> out) {
    String prefix = kunci(aspek);
    String nama = aspek.label();
    if (list.size() > Aspek5C.MAKS_INDIKATOR) {
      out.add(
          ScoringPesan.blocking(
              prefix, nama + ": indikator maksimal " + Aspek5C.MAKS_INDIKATOR));
    }
    Set<TipeIndikator> otomatisTerpakai = EnumSet.noneOf(TipeIndikator.class);
    Map<KolomBobot, BigDecimal> total = new EnumMap<>(KolomBobot.class);
    for (KolomBobot k : aspek.kolomBobot()) {
      total.put(k, BigDecimal.ZERO);
    }

    for (int i = 0; i < list.size(); i++) {
      IndikatorParameter ip = list.get(i);
      String field = prefix + "[" + i + "]";
      if (ip == null) {
        out.add(ScoringPesan.blocking(field, nama + ": indikator ke-" + (i + 1) + " kosong"));
        continue;
      }
      String label = kosong(ip.label()) ? "ke-" + (i + 1) : ip.label().trim();
      if (kosong(ip.label())) {
        out.add(
            ScoringPesan.blocking(
                field + ".label", nama + ": label indikator ke-" + (i + 1) + " wajib diisi"));
      }
      if (ip.tipe() == null || !aspek.tipeDiizinkan().contains(ip.tipe())) {
        out.add(
            ScoringPesan.blocking(
                field + ".tipe",
                nama + ": tipe indikator \"" + label + "\" tidak berlaku untuk aspek ini"));
      } else if (ip.tipe().isOtomatis() && !otomatisTerpakai.add(ip.tipe())) {
        out.add(
            ScoringPesan.blocking(
                field + ".tipe",
                nama + ": tipe " + ip.tipe() + " hanya boleh dipakai satu kali"));
      }

      Map<KolomBobot, BigDecimal> bobot = ip.bobot() == null ? Map.of() : ip.bobot();
      for (KolomBobot k : bobot.keySet()) {
        if (!aspek.kolomBobot().contains(k)) {
          out.add(
              ScoringPesan.blocking(
                  field + ".bobot." + k,
                  nama + ": kolom bobot " + k.label() + " tidak berlaku untuk aspek ini"));
        }
      }
      for (KolomBobot k : aspek.kolomBobot()) {
        BigDecimal v = bobot.get(k);
        if (!persenValid(v)) {
          out.add(
              ScoringPesan.blocking(
                  field + ".bobot." + k,
                  nama + ": bobot" + namaKolom(aspek, k) + " \"" + label
                      + "\" harus antara 0% dan 100%"));
        } else {
          total.merge(k, v, BigDecimal::add);
        }
      }
    }

    for (KolomBobot k : aspek.kolomBobot()) {
      BigDecimal t = total.get(k);
      if (t.signum() != 0 && t.compareTo(SERATUS) != 0) {
        String konteks = aspek.kolomBobot().size() == 1 ? nama : nama + " – " + k.label();
        out.add(ScoringPesan.blocking(prefix, MSG_TOTAL_BOBOT + " (" + konteks + ")"));
      }
    }
  }

  private static String namaKolom(Aspek5C aspek, KolomBobot k) {
    return aspek.kolomBobot().size() == 1 ? "" : " " + k.label();
  }

  private static void parameterAmbangCapacity(AmbangCapacity a, List<ScoringPesan> out) {
    if (a == null) {
      out.add(ScoringPesan.blocking("ambangCapacity", "Ambang Capacity wajib diisi"));
      return;
    }
    ambangNaik(
        a.pertumbuhanAsetPersen(),
        4,
        "ambangCapacity.pertumbuhanAsetPersen",
        "Ambang Pertumbuhan Aset harus 4 angka berurutan naik",
        out);
    ambangNaik(
        a.npmPersen(),
        4,
        "ambangCapacity.npmPersen",
        "Ambang Net Profit Margin harus 4 angka berurutan naik",
        out);
    ambangNaik(a.iscr(), 4, "ambangCapacity.iscr", "Ambang ISCR harus 4 angka berurutan naik", out);
    ambangNaik(a.dscr(), 4, "ambangCapacity.dscr", "Ambang DSCR harus 4 angka berurutan naik", out);
  }

  private static void parameterJenisAgunan(
      List<JenisAgunanParameter> list, List<ScoringPesan> out) {
    if (list == null || list.isEmpty()) {
      out.add(ScoringPesan.blocking("jenisAgunan", "Daftar jenis agunan wajib diisi"));
      return;
    }
    if (list.size() > MAKS_JENIS_AGUNAN) {
      out.add(
          ScoringPesan.blocking(
              "jenisAgunan", "Jenis agunan maksimal " + MAKS_JENIS_AGUNAN + " baris"));
    }
    Set<String> nama = new HashSet<>();
    for (int i = 0; i < list.size(); i++) {
      JenisAgunanParameter j = list.get(i);
      String field = "jenisAgunan[" + i + "]";
      if (j == null || kosong(j.nama())) {
        out.add(
            ScoringPesan.blocking(
                field + ".nama", "Nama jenis agunan ke-" + (i + 1) + " wajib diisi"));
        continue;
      }
      String n = j.nama().trim();
      if (!nama.add(n.toLowerCase(Locale.ROOT))) {
        out.add(
            ScoringPesan.blocking(field + ".nama", "Nama jenis agunan \"" + n + "\" ganda"));
      }
      if (j.skala() == null || j.skala() < 1 || j.skala() > 5) {
        out.add(
            ScoringPesan.blocking(
                field + ".skala", "Skala jenis agunan \"" + n + "\" harus 1 sampai 5"));
      }
    }
  }

  private static void parameterRekap(BobotRekap r, List<ScoringPesan> out) {
    if (r == null) {
      out.add(ScoringPesan.blocking("bobotRekap", "Bobot Rekap 5C wajib diisi"));
      return;
    }
    rekapKolom(r.ktaPengusaha(), "bobotRekap.ktaPengusaha", "KTA – Pengusaha", out);
    rekapKolom(r.ktaNonPengusaha(), "bobotRekap.ktaNonPengusaha", "KTA – Non Pengusaha", out);
    rekapKolom(r.nonKtaPengusaha(), "bobotRekap.nonKtaPengusaha", "Non KTA – Pengusaha", out);
    rekapKolom(
        r.nonKtaNonPengusaha(), "bobotRekap.nonKtaNonPengusaha", "Non KTA – Non Pengusaha", out);
  }

  private static void rekapKolom(
      BobotAspek b, String field, String konteks, List<ScoringPesan> out) {
    if (b == null) {
      out.add(ScoringPesan.blocking(field, MSG_TOTAL_BOBOT_REKAP + " (" + konteks + ")"));
      return;
    }
    BigDecimal total = BigDecimal.ZERO;
    for (Aspek5C aspek : Aspek5C.values()) {
      BigDecimal v = b.untuk(aspek);
      if (!persenValid(v)) {
        out.add(
            ScoringPesan.blocking(
                field + "." + kunci(aspek),
                "Bobot Rekap " + aspek.label() + " (" + konteks + ") harus antara 0% dan 100%"));
        return;
      }
      total = total.add(v);
    }
    if (total.compareTo(SERATUS) != 0) {
      out.add(ScoringPesan.blocking(field, MSG_TOTAL_BOBOT_REKAP + " (" + konteks + ")"));
    }
  }

  private static void parameterDefaultInput(DefaultInput d, List<ScoringPesan> out) {
    if (d == null) {
      out.add(ScoringPesan.blocking("defaultInput", "Nilai default input wajib diisi"));
      return;
    }
    if (!persenValid(d.nilaiLikuidasiPersen())) {
      out.add(
          ScoringPesan.blocking(
              "defaultInput.nilaiLikuidasiPersen",
              "Default nilai likuidasi harus antara 0% dan 100%"));
    }
    if (!persenValid(d.danaTersediaPersen())) {
      out.add(
          ScoringPesan.blocking(
              "defaultInput.danaTersediaPersen",
              "Default dana tersedia harus antara 0% dan 100%"));
    }
    if (d.jangkaWaktuBulan() == null
        || d.jangkaWaktuBulan() < JANGKA_MIN
        || d.jangkaWaktuBulan() > JANGKA_MAKS) {
      out.add(
          ScoringPesan.blocking(
              "defaultInput.jangkaWaktuBulan",
              "Default jangka waktu harus antara " + JANGKA_MIN + " dan " + JANGKA_MAKS
                  + " bulan"));
    }
    if (!persenValid(d.sukuBungaFlatPerBulanPersen())) {
      out.add(
          ScoringPesan.blocking(
              "defaultInput.sukuBungaFlatPerBulanPersen",
              "Default suku bunga harus antara 0% dan 100%"));
    }
  }

  private static void ambangNaik(
      List<BigDecimal> ambang, int jumlah, String field, String pesan, List<ScoringPesan> out) {
    if (!naik(ambang, jumlah)) {
      out.add(ScoringPesan.blocking(field, pesan));
    }
  }

  /** Tepat {@code jumlah} angka, tidak ada yang kosong, berurutan naik tegas. */
  private static boolean naik(List<BigDecimal> list, int jumlah) {
    if (list == null || list.size() != jumlah) {
      return false;
    }
    for (int i = 0; i < jumlah; i++) {
      if (list.get(i) == null) {
        return false;
      }
      if (i > 0 && list.get(i).compareTo(list.get(i - 1)) <= 0) {
        return false;
      }
    }
    return true;
  }

  // ================================================================ util

  private static ScoringInput kosong() {
    return new ScoringInput(null, null, null, null, null, null, null, null, null);
  }

  private static DataPemohonInput pemohon(ScoringInput in) {
    return in.dataPemohon() == null
        ? new DataPemohonInput(null, null, null, null, null, null, null, null)
        : in.dataPemohon();
  }

  private static String kunci(Aspek5C aspek) {
    return aspek.name().toLowerCase(Locale.ROOT);
  }

  private static void wajib(Object nilai, String field, String pesan, List<ScoringPesan> out) {
    if (nilai == null) {
      out.add(ScoringPesan.blocking(field, pesan));
    }
  }

  private static void tidakNegatif(
      String field, String nama, BigDecimal nilai, List<ScoringPesan> out) {
    if (negatif(nilai)) {
      out.add(ScoringPesan.blocking(field, nama + " tidak boleh negatif"));
    }
  }

  private static boolean kosong(String s) {
    return s == null || s.isBlank();
  }

  private static boolean negatif(BigDecimal v) {
    return v != null && v.signum() < 0;
  }

  private static boolean persenValid(BigDecimal v) {
    return v != null && v.signum() >= 0 && v.compareTo(SERATUS) <= 0;
  }

  private static <T> List<T> daftar(List<T> list) {
    return list == null ? List.of() : list;
  }
}
