package com.motokredit.scoring.service;

import com.motokredit.scoring.model.Aspek5C;
import com.motokredit.scoring.model.KategoriKelayakan;
import com.motokredit.scoring.model.KepemilikanAgunan;
import com.motokredit.scoring.model.KolomBobot;
import com.motokredit.scoring.model.ScoringHasil;
import com.motokredit.scoring.model.ScoringHasil.AspekHasil;
import com.motokredit.scoring.model.ScoringHasil.CollateralDetailHasil;
import com.motokredit.scoring.model.ScoringHasil.FaktorHasil;
import com.motokredit.scoring.model.ScoringHasil.IndikatorHasil;
import com.motokredit.scoring.model.ScoringHasil.KeuanganHasil;
import com.motokredit.scoring.model.ScoringHasil.KonsumsiHasil;
import com.motokredit.scoring.model.ScoringHasil.NilaiAgunanHasil;
import com.motokredit.scoring.model.ScoringHasil.RasioHasil;
import com.motokredit.scoring.model.ScoringHasil.RasioTahunHasil;
import com.motokredit.scoring.model.ScoringHasil.RekapBarisHasil;
import com.motokredit.scoring.model.ScoringHasil.RekapHasil;
import com.motokredit.scoring.model.ScoringHasil.RencanaUsulanHasil;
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
import com.motokredit.scoring.model.ScoringParameterData.BobotAspek;
import com.motokredit.scoring.model.ScoringParameterData.DefaultInput;
import com.motokredit.scoring.model.ScoringParameterData.IndikatorParameter;
import com.motokredit.scoring.model.ScoringParameterData.JenisAgunanParameter;
import com.motokredit.scoring.model.SkemaKredit;
import com.motokredit.scoring.model.StatusRasio;
import com.motokredit.scoring.model.TipeIndikator;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.springframework.stereotype.Component;

/**
 * Satu-satunya tempat hitung Scoring Kredit (Konsumsi). Fungsi murni: input + parameter snapshot →
 * hasil. Data kosong tidak pernah menghasilkan skala; validasi ada di {@link ScoringValidator}.
 */
@Component
public class ScoringCalculator {

  public static final String TANPA_AGUNAN = "Tanpa Agunan";
  public static final String KALIMAT_OVERRIDE_COLLATERAL =
      "Karena score penilaian Collateral dibawah minimum, maka kesimpulan akhir Tidak layak";
  public static final String AWALAN_HASIL_PENILAIAN = "Hasil penilaian: ";

  private static final int SKALA = 2;
  private static final RoundingMode PEMBULATAN = RoundingMode.HALF_UP;
  private static final BigDecimal SERATUS = new BigDecimal("100");
  private static final BigDecimal SKOR_MAKS = new BigDecimal("5.00");
  private static final BigDecimal NOL = BigDecimal.ZERO.setScale(SKALA);

  private static final ScoringInput INPUT_KOSONG =
      new ScoringInput(null, null, null, null, null, null, null, null, null);
  private static final DataPemohonInput PEMOHON_KOSONG =
      new DataPemohonInput(null, null, null, null, null, null, null, null);
  private static final NilaiAgunanInput AGUNAN_KOSONG =
      new NilaiAgunanInput(null, null, null, null, null, null, null, null);
  private static final KonsumsiInput KONSUMSI_KOSONG =
      new KonsumsiInput(null, null, null, null, null, false, null);
  private static final KeuanganTahunInput TAHUN_KOSONG =
      new KeuanganTahunInput(null, null, null, null, null, null);
  private static final DefaultInput DEFAULT_KOSONG = new DefaultInput(null, null, null, null);

  public ScoringHasil hitung(ScoringInput input, ScoringParameterData param) {
    ScoringInput in = input == null ? INPUT_KOSONG : input;
    DataPemohonInput pemohon = in.dataPemohon() == null ? PEMOHON_KOSONG : in.dataPemohon();
    DefaultInput def = param.defaultInput() == null ? DEFAULT_KOSONG : param.defaultInput();

    NilaiAgunanHasil agunan = hitungNilaiAgunan(pemohon, in.nilaiAgunan(), def);
    KonsumsiHasil konsumsi = hitungKonsumsi(pemohon, in.konsumsi(), def, agunan.nilaiLikuidasi());
    KeuanganHasil keuangan = hitungKeuangan(in.keuangan());

    AspekHasil character = hitungAspek(Aspek5C.CHARACTER, pemohon, in, param, tipe -> null);
    AspekHasil capacity =
        hitungAspek(
            Aspek5C.CAPACITY, pemohon, in, param, tipe -> otomatisCapacity(tipe, keuangan, param));
    AspekHasil capital = hitungAspek(Aspek5C.CAPITAL, pemohon, in, param, tipe -> null);
    AspekHasil condition = hitungAspek(Aspek5C.CONDITION, pemohon, in, param, tipe -> null);

    Otomatis jenisAgunan = otomatisJenisAgunan(pemohon.jenisAgunan(), param);
    Otomatis rasioAgunan = otomatisRasioAgunan(agunan, konsumsi.usulanPlafon(), param);
    AspekHasil collateralMentah =
        hitungAspek(
            Aspek5C.COLLATERAL,
            pemohon,
            in,
            param,
            tipe ->
                switch (tipe) {
                  case JENIS_AGUNAN -> jenisAgunan;
                  case RASIO_AGUNAN -> rasioAgunan;
                  default -> null;
                });
    CollateralDetailHasil collateralDetail =
        hitungCollateralDetail(
            pemohon, param, agunan, konsumsi, jenisAgunan, rasioAgunan, collateralMentah);
    AspekHasil collateral =
        new AspekHasil(
            collateralMentah.aspek(),
            collateralMentah.kolomBobot(),
            collateralMentah.indikator(),
            collateralMentah.totalBobot(),
            collateralMentah.jumlahHasil(),
            collateralDetail.skor(),
            collateralMentah.lengkap());

    List<AspekHasil> semua = List.of(character, capacity, capital, condition, collateral);
    RekapHasil rekap = hitungRekap(pemohon, param, semua);

    return new ScoringHasil(
        agunan,
        konsumsi,
        keuangan,
        character,
        capacity,
        capital,
        condition,
        collateral,
        collateralDetail,
        rekap);
  }

  public static boolean isTanpaAgunan(String jenisAgunan) {
    return jenisAgunan != null && TANPA_AGUNAN.equalsIgnoreCase(jenisAgunan.trim());
  }

  /** Cari jenis agunan di daftar parameter (nama dibandingkan tanpa beda huruf besar/kecil). */
  public static JenisAgunanParameter cariJenisAgunan(String nama, ScoringParameterData param) {
    if (nama == null || nama.isBlank() || param.jenisAgunan() == null) {
      return null;
    }
    String kunci = nama.trim();
    for (JenisAgunanParameter j : param.jenisAgunan()) {
      if (j != null && j.nama() != null && j.nama().trim().equalsIgnoreCase(kunci)) {
        return j;
      }
    }
    return null;
  }

  // ---------------------------------------------------------------- Nilai Agunan

  private NilaiAgunanHasil hitungNilaiAgunan(
      DataPemohonInput pemohon, NilaiAgunanInput input, DefaultInput def) {
    NilaiAgunanInput na = input == null ? AGUNAN_KOSONG : input;
    boolean tanpaAgunan = isTanpaAgunan(pemohon.jenisAgunan());

    BigDecimal totalHarga = BigDecimal.ZERO;
    int jumlahSumber = 0;
    for (SumberHargaInput s : daftar(na.sumberHarga())) {
      if (s != null && positif(s.harga())) {
        totalHarga = totalHarga.add(s.harga());
        jumlahSumber++;
      }
    }
    BigDecimal rataRata =
        jumlahSumber == 0
            ? NOL
            : totalHarga.divide(BigDecimal.valueOf(jumlahSumber), SKALA, PEMBULATAN);

    List<FaktorHasil> pengurang = hitungFaktor(na.faktorPengurang(), rataRata);
    List<FaktorHasil> penambah = hitungFaktor(na.faktorPenambah(), rataRata);
    BigDecimal jumlahPengurang = jumlahFaktor(pengurang);
    BigDecimal jumlahPenambah = jumlahFaktor(penambah);
    BigDecimal nilaiAgunan = rataRata.subtract(jumlahPengurang).add(jumlahPenambah);
    BigDecimal hasilTaksasi = tanpaAgunan ? NOL : nilaiAgunan;

    BigDecimal likuidasiPersen =
        na.nilaiLikuidasiPersen() != null
            ? na.nilaiLikuidasiPersen()
            : def.nilaiLikuidasiPersen();
    BigDecimal nilaiLikuidasi =
        likuidasiPersen == null ? null : persenDari(hasilTaksasi, likuidasiPersen);

    return new NilaiAgunanHasil(
        tanpaAgunan,
        jumlahSumber,
        rataRata,
        pengurang,
        jumlahPengurang,
        penambah,
        jumlahPenambah,
        nilaiAgunan,
        hasilTaksasi,
        likuidasiPersen,
        nilaiLikuidasi);
  }

  private static List<FaktorHasil> hitungFaktor(List<FaktorInput> rows, BigDecimal rataRata) {
    List<FaktorHasil> out = new ArrayList<>();
    for (FaktorInput f : daftar(rows)) {
      if (f == null) {
        out.add(new FaktorHasil(null, null, null, null));
        continue;
      }
      BigDecimal nilai = f.persen() == null ? null : persenDari(rataRata, f.persen());
      out.add(new FaktorHasil(f.label(), f.penjelasan(), f.persen(), nilai));
    }
    return out;
  }

  private static BigDecimal jumlahFaktor(List<FaktorHasil> rows) {
    BigDecimal total = NOL;
    for (FaktorHasil f : rows) {
      if (f.nilai() != null) {
        total = total.add(f.nilai());
      }
    }
    return total;
  }

  // ---------------------------------------------------------------- Konsumsi

  private KonsumsiHasil hitungKonsumsi(
      DataPemohonInput pemohon,
      KonsumsiInput input,
      DefaultInput def,
      BigDecimal nilaiLikuidasi) {
    KonsumsiInput k = input == null ? KONSUMSI_KOSONG : input;
    BigDecimal totalPenghasilan = jumlahPos(k.penghasilan());
    BigDecimal totalPengeluaran = jumlahPos(k.pengeluaran());
    BigDecimal saldo = totalPenghasilan.subtract(totalPengeluaran);

    BigDecimal danaPersen =
        k.danaTersediaPersen() != null ? k.danaTersediaPersen() : def.danaTersediaPersen();
    BigDecimal danaTersedia = danaPersen == null ? null : persenDari(saldo, danaPersen);
    Integer jangka = k.jangkaWaktuBulan() != null ? k.jangkaWaktuBulan() : def.jangkaWaktuBulan();
    BigDecimal bunga =
        k.sukuBungaFlatPerBulanPersen() != null
            ? k.sukuBungaFlatPerBulanPersen()
            : def.sukuBungaFlatPerBulanPersen();
    BigDecimal plafonTertinggi = plafonTertinggi(danaTersedia, jangka, bunga);

    BigDecimal nominal = skala2(pemohon.nominalPermohonan());
    BigDecimal usulan;
    if (k.usulanPlafonOverride()) {
      usulan = skala2(k.usulanPlafon());
    } else {
      usulan = nominal == null || plafonTertinggi == null ? null : nominal.min(plafonTertinggi);
    }
    boolean melebihi =
        k.usulanPlafonOverride()
            && usulan != null
            && plafonTertinggi != null
            && usulan.compareTo(plafonTertinggi) > 0;

    return new KonsumsiHasil(
        totalPenghasilan,
        totalPengeluaran,
        saldo,
        danaPersen,
        danaTersedia,
        jangka,
        bunga,
        plafonTertinggi,
        k.usulanPlafonOverride(),
        usulan,
        melebihi,
        new RencanaUsulanHasil(nominal, nilaiLikuidasi, usulan, jangka));
  }

  /** jangka × dana / (1 + bunga × jangka); tidak dibulatkan ke ribuan. */
  static BigDecimal plafonTertinggi(BigDecimal danaTersedia, Integer jangka, BigDecimal bungaPersen) {
    if (danaTersedia == null || jangka == null || jangka <= 0 || bungaPersen == null) {
      return null;
    }
    BigDecimal n = BigDecimal.valueOf(jangka);
    BigDecimal pembagi = BigDecimal.ONE.add(bungaPersen.multiply(n).divide(SERATUS));
    if (pembagi.signum() <= 0) {
      return null;
    }
    return danaTersedia.multiply(n).divide(pembagi, SKALA, PEMBULATAN);
  }

  private static BigDecimal jumlahPos(List<PosDanaInput> rows) {
    BigDecimal total = NOL;
    for (PosDanaInput p : daftar(rows)) {
      if (p != null && p.jumlah() != null) {
        total = total.add(p.jumlah());
      }
    }
    return total.setScale(SKALA, PEMBULATAN);
  }

  // ---------------------------------------------------------------- Keuangan (Capacity)

  private KeuanganHasil hitungKeuangan(KeuanganInput input) {
    KeuanganInput k = input == null ? new KeuanganInput(null, null, null) : input;
    KeuanganTahunInput ini = k.tahunIni() == null ? TAHUN_KOSONG : k.tahunIni();
    KeuanganTahunInput lalu = k.tahunLalu() == null ? TAHUN_KOSONG : k.tahunLalu();

    RasioHasil pertumbuhan =
        ini.jumlahAset() == null || lalu.jumlahAset() == null
            ? belumLengkap()
            : rasio(
                ini.jumlahAset().subtract(lalu.jumlahAset()).multiply(SERATUS),
                lalu.jumlahAset());

    return new KeuanganHasil(
        k.tahunData(),
        k.tahunData() == null ? null : k.tahunData() - 1,
        pertumbuhan,
        rasioTahun(ini),
        rasioTahun(lalu));
  }

  private static RasioTahunHasil rasioTahun(KeuanganTahunInput t) {
    RasioHasil npm =
        t.labaBersih() == null
            ? belumLengkap()
            : rasio(t.labaBersih().multiply(SERATUS), t.totalPendapatan());
    RasioHasil iscr = rasio(t.labaOperasional(), t.kewajibanBunga12Bulan());
    RasioHasil dscr =
        t.angsuranPokok12Bulan() == null || t.kewajibanBunga12Bulan() == null
            ? belumLengkap()
            : rasio(t.labaBersih(), t.angsuranPokok12Bulan().add(t.kewajibanBunga12Bulan()));
    return new RasioTahunHasil(npm, iscr, dscr);
  }

  private static RasioHasil rasio(BigDecimal pembilang, BigDecimal penyebut) {
    if (pembilang == null || penyebut == null) {
      return belumLengkap();
    }
    if (penyebut.signum() == 0) {
      return new RasioHasil(null, StatusRasio.TIDAK_DAPAT_DIHITUNG);
    }
    return new RasioHasil(pembilang.divide(penyebut, SKALA, PEMBULATAN), StatusRasio.OK);
  }

  private static RasioHasil belumLengkap() {
    return new RasioHasil(null, StatusRasio.DATA_BELUM_LENGKAP);
  }

  private static Otomatis otomatisCapacity(
      TipeIndikator tipe, KeuanganHasil keuangan, ScoringParameterData param) {
    RasioHasil r =
        switch (tipe) {
          case PERTUMBUHAN_ASET -> keuangan.pertumbuhanAsetPersen();
          case NPM -> keuangan.tahunIni().npmPersen();
          case ISCR -> keuangan.tahunIni().iscr();
          case DSCR -> keuangan.tahunIni().dscr();
          default -> null;
        };
    if (r == null) {
      return null;
    }
    List<BigDecimal> ambang =
        param.ambangCapacity() == null ? null : param.ambangCapacity().untuk(tipe);
    Integer skala = r.status() == StatusRasio.OK ? skalaLebihDari(r.nilai(), ambang) : null;
    return new Otomatis(r.nilai(), r.status(), skala);
  }

  /** Skala 5 bila &gt; ambang[3], 4 bila &gt; ambang[2], …, 2 bila &gt; ambang[0], selain itu 1. */
  static Integer skalaLebihDari(BigDecimal nilai, List<BigDecimal> ambang) {
    if (nilai == null || !ambangLengkap(ambang)) {
      return null;
    }
    for (int i = 3; i >= 0; i--) {
      if (nilai.compareTo(ambang.get(i)) > 0) {
        return i + 2;
      }
    }
    return 1;
  }

  // ---------------------------------------------------------------- Collateral

  private static Otomatis otomatisJenisAgunan(String jenisAgunan, ScoringParameterData param) {
    JenisAgunanParameter j = cariJenisAgunan(jenisAgunan, param);
    if (j == null || j.skala() == null) {
      return new Otomatis(null, StatusRasio.DATA_BELUM_LENGKAP, null);
    }
    return new Otomatis(null, StatusRasio.OK, j.skala());
  }

  private static Otomatis otomatisRasioAgunan(
      NilaiAgunanHasil agunan, BigDecimal usulanPlafon, ScoringParameterData param) {
    if (agunan.nilaiLikuidasi() == null
        || usulanPlafon == null
        || (!agunan.tanpaAgunan() && agunan.jumlahSumberHarga() == 0)) {
      return new Otomatis(null, StatusRasio.DATA_BELUM_LENGKAP, null);
    }
    if (usulanPlafon.signum() <= 0) {
      return new Otomatis(null, StatusRasio.TIDAK_DAPAT_DIHITUNG, null);
    }
    BigDecimal rasio = agunan.nilaiLikuidasi().divide(usulanPlafon, SKALA, PEMBULATAN);
    return new Otomatis(rasio, StatusRasio.OK, skalaKurangDari(rasio, param.ambangRasioAgunan()));
  }

  /** Skala 1 bila &lt; ambang[0], 2 bila &lt; ambang[1], …, 4 bila &lt; ambang[3], selain itu 5. */
  static Integer skalaKurangDari(BigDecimal nilai, List<BigDecimal> ambang) {
    if (nilai == null || !ambangLengkap(ambang)) {
      return null;
    }
    for (int i = 0; i < 4; i++) {
      if (nilai.compareTo(ambang.get(i)) < 0) {
        return i + 1;
      }
    }
    return 5;
  }

  private static CollateralDetailHasil hitungCollateralDetail(
      DataPemohonInput pemohon,
      ScoringParameterData param,
      NilaiAgunanHasil agunan,
      KonsumsiHasil konsumsi,
      Otomatis jenisAgunan,
      Otomatis rasioAgunan,
      AspekHasil mentah) {
    boolean pihakLain = pemohon.kepemilikanAgunan() == KepemilikanAgunan.MILIK_PIHAK_LAIN;
    BigDecimal persen =
        pihakLain && param.faktorPengurangPihakLainPersen() != null
            ? param.faktorPengurangPihakLainPersen()
            : BigDecimal.ZERO;
    BigDecimal subtotal = mentah.skor();
    BigDecimal pengurang = null;
    BigDecimal skor = null;
    if (subtotal != null) {
      BigDecimal pengurangMentah = subtotal.multiply(persen).divide(SERATUS);
      pengurang = pengurangMentah.setScale(SKALA, PEMBULATAN);
      skor = subtotal.subtract(pengurangMentah).setScale(SKALA, PEMBULATAN);
    }
    return new CollateralDetailHasil(
        pemohon.jenisAgunan(),
        jenisAgunan.skala(),
        agunan.nilaiLikuidasi(),
        konsumsi.usulanPlafon(),
        rasioAgunan.nilai(),
        subtotal,
        pihakLain,
        persen,
        pengurang,
        skor);
  }

  // ---------------------------------------------------------------- 5C

  private static AspekHasil hitungAspek(
      Aspek5C aspek,
      DataPemohonInput pemohon,
      ScoringInput in,
      ScoringParameterData param,
      Function<TipeIndikator, Otomatis> otomatis) {
    KolomBobot kolom = aspek.kolomUntuk(pemohon.pekerjaan(), pemohon.jenisPemohon());
    List<IndikatorParameter> params = param.indikator(aspek);
    List<IndikatorInput> inputs = in.indikator(aspek);

    List<IndikatorHasil> rows = new ArrayList<>();
    BigDecimal totalBobot = NOL;
    BigDecimal jumlahHasil = NOL;
    boolean lengkap = kolom != null;
    for (int i = 0; i < params.size(); i++) {
      IndikatorParameter ip = params.get(i);
      IndikatorInput ii = i < inputs.size() ? inputs.get(i) : null;
      TipeIndikator tipe = ip.tipe() == null ? TipeIndikator.MANUAL : ip.tipe();
      BigDecimal bobot = kolom == null ? null : ip.bobotKolom(kolom);

      BigDecimal acuan = null;
      StatusRasio status = null;
      Integer skala;
      if (tipe.isOtomatis()) {
        Otomatis o = otomatis.apply(tipe);
        if (o == null) {
          o = new Otomatis(null, StatusRasio.DATA_BELUM_LENGKAP, null);
        }
        acuan = o.nilai();
        status = o.status();
        skala = o.skala();
      } else {
        skala = ii == null ? null : skalaManual(ii.skala());
      }

      BigDecimal hasil = null;
      if (bobot != null && skala != null) {
        hasil = persenDari(BigDecimal.valueOf(skala), bobot);
        jumlahHasil = jumlahHasil.add(hasil);
      }
      if (bobot != null) {
        totalBobot = totalBobot.add(bobot);
        if (bobot.signum() > 0 && skala == null) {
          lengkap = false;
        }
      }
      String keterangan = ii == null ? null : ii.keterangan();
      rows.add(
          new IndikatorHasil(ip.label(), tipe, bobot, acuan, status, skala, hasil, keterangan));
    }

    if (kolom == null) {
      return new AspekHasil(aspek, null, rows, null, null, null, false);
    }
    return new AspekHasil(
        aspek,
        kolom,
        rows,
        totalBobot.setScale(SKALA, PEMBULATAN),
        jumlahHasil,
        jumlahHasil.min(SKOR_MAKS),
        lengkap);
  }

  private static Integer skalaManual(Integer skala) {
    return skala != null && skala >= 1 && skala <= 5 ? skala : null;
  }

  private static RekapHasil hitungRekap(
      DataPemohonInput pemohon, ScoringParameterData param, List<AspekHasil> aspek) {
    SkemaKredit skema = pemohon.skemaKredit();
    BobotAspek bobotRekap =
        param.bobotRekap() == null ? null : param.bobotRekap().untuk(skema, pemohon.pekerjaan());

    List<RekapBarisHasil> baris = new ArrayList<>();
    BigDecimal totalBobot = NOL;
    BigDecimal jumlah = NOL;
    boolean lengkap = bobotRekap != null;
    for (AspekHasil a : aspek) {
      BigDecimal bobot = bobotRekap == null ? null : bobotRekap.untuk(a.aspek());
      BigDecimal hasil = null;
      if (bobot != null && a.skor() != null) {
        hasil = persenDari(a.skor(), bobot);
        jumlah = jumlah.add(hasil);
      }
      if (bobot != null) {
        totalBobot = totalBobot.add(bobot);
        if (bobot.signum() > 0 && (a.skor() == null || !a.lengkap())) {
          lengkap = false;
        }
      }
      baris.add(new RekapBarisHasil(a.aspek(), a.aspek().label(), bobot, a.skor(), hasil));
    }

    BigDecimal totalSkor = bobotRekap == null ? null : jumlah.min(SKOR_MAKS);
    KategoriKelayakan kategori = kategori(totalSkor, param.batasAtasKategori());

    BigDecimal skorCollateral = aspek.get(Aspek5C.COLLATERAL.ordinal()).skor();
    BigDecimal minimum = param.minimumCollateral();
    boolean override =
        skema == SkemaKredit.NON_KTA
            && skorCollateral != null
            && minimum != null
            && skorCollateral.compareTo(minimum) < 0;
    KategoriKelayakan akhir = override ? KategoriKelayakan.TIDAK_LAYAK : kategori;
    String kalimat;
    if (override) {
      kalimat = KALIMAT_OVERRIDE_COLLATERAL;
    } else {
      kalimat = akhir == null ? null : AWALAN_HASIL_PENILAIAN + akhir.label();
    }

    return new RekapHasil(
        skema,
        pemohon.pekerjaan(),
        baris,
        bobotRekap == null ? null : totalBobot.setScale(SKALA, PEMBULATAN),
        totalSkor,
        kategori,
        minimum,
        override,
        akhir,
        akhir == null ? null : akhir.label(),
        kalimat,
        lengkap);
  }

  /** Pita berdasarkan "lebih dari batas atas sebelumnya": 2.00 Tidak layak, 2.01 Kurang layak. */
  static KategoriKelayakan kategori(BigDecimal totalSkor, List<BigDecimal> batasAtas) {
    if (totalSkor == null || batasAtas == null || batasAtas.size() < 5) {
      return null;
    }
    KategoriKelayakan[] urut = KategoriKelayakan.values();
    for (int i = 0; i < 4; i++) {
      BigDecimal batas = batasAtas.get(i);
      if (batas != null && totalSkor.compareTo(batas) <= 0) {
        return urut[i];
      }
    }
    return KategoriKelayakan.SANGAT_LAYAK;
  }

  // ---------------------------------------------------------------- util

  /** ROUND(nilai × persen / 100, 2). */
  private static BigDecimal persenDari(BigDecimal nilai, BigDecimal persen) {
    return nilai.multiply(persen).divide(SERATUS).setScale(SKALA, PEMBULATAN);
  }

  private static BigDecimal skala2(BigDecimal v) {
    return v == null ? null : v.setScale(SKALA, PEMBULATAN);
  }

  private static boolean positif(BigDecimal v) {
    return v != null && v.signum() > 0;
  }

  private static boolean ambangLengkap(List<BigDecimal> ambang) {
    return ambang != null
        && ambang.size() >= 4
        && ambang.stream().limit(4).allMatch(a -> a != null);
  }

  private static <T> List<T> daftar(List<T> list) {
    return list == null ? List.of() : list;
  }

  private record Otomatis(BigDecimal nilai, StatusRasio status, Integer skala) {}
}
