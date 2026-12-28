package com.motokredit.scoring.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.List;

/**
 * Hasil hitung lengkap (jsonb {@code scoring_kredit.hasil}). Uang skala 2; skor dan rasio skala 2;
 * persen sebagai angka persen. {@code null} = belum dapat dihitung karena data belum diisi.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ScoringHasil(
    NilaiAgunanHasil nilaiAgunan,
    KonsumsiHasil konsumsi,
    KeuanganHasil keuangan,
    AspekHasil character,
    AspekHasil capacity,
    AspekHasil capital,
    AspekHasil condition,
    AspekHasil collateral,
    CollateralDetailHasil collateralDetail,
    RekapHasil rekap) {

  public AspekHasil aspek(Aspek5C aspek) {
    return switch (aspek) {
      case CHARACTER -> character;
      case CAPACITY -> capacity;
      case CAPITAL -> capital;
      case CONDITION -> condition;
      case COLLATERAL -> collateral;
    };
  }

  /**
   * @param jumlahSumberHarga jumlah sumber dengan harga &gt; 0 (yang dirata-rata)
   * @param hasilTaksasi 0 bila Tanpa Agunan, selain itu = nilaiAgunan
   */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record NilaiAgunanHasil(
      boolean tanpaAgunan,
      int jumlahSumberHarga,
      BigDecimal hargaRataRata,
      List<FaktorHasil> faktorPengurang,
      BigDecimal jumlahPengurang,
      List<FaktorHasil> faktorPenambah,
      BigDecimal jumlahPenambah,
      BigDecimal nilaiAgunan,
      BigDecimal hasilTaksasi,
      BigDecimal nilaiLikuidasiPersen,
      BigDecimal nilaiLikuidasi) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record FaktorHasil(String label, String penjelasan, BigDecimal persen, BigDecimal nilai) {}

  /**
   * @param danaTersediaPersen nilai efektif (input atau default parameter)
   * @param usulanPlafon override analis, atau min(nominal permohonan, plafon tertinggi)
   */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record KonsumsiHasil(
      BigDecimal totalPenghasilan,
      BigDecimal totalPengeluaran,
      BigDecimal saldoDana,
      BigDecimal danaTersediaPersen,
      BigDecimal danaTersedia,
      Integer jangkaWaktuBulan,
      BigDecimal sukuBungaFlatPerBulanPersen,
      BigDecimal plafonTertinggi,
      boolean usulanPlafonOverride,
      BigDecimal usulanPlafon,
      boolean usulanMelebihiPlafon,
      RencanaUsulanHasil rencanaUsulan) {}

  /** @param nilaiAgunan = nilai likuidasi */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record RencanaUsulanHasil(
      BigDecimal permohonanKredit,
      BigDecimal nilaiAgunan,
      BigDecimal usulanPlafon,
      Integer jangkaWaktuBulan) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record KeuanganHasil(
      Integer tahunData,
      Integer tahunSebelumnya,
      RasioHasil pertumbuhanAsetPersen,
      RasioTahunHasil tahunIni,
      RasioTahunHasil tahunLalu) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record RasioTahunHasil(RasioHasil npmPersen, RasioHasil iscr, RasioHasil dscr) {}

  /** @param nilai null bila {@code status} bukan OK */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record RasioHasil(BigDecimal nilai, StatusRasio status) {}

  /**
   * @param kolomBobot null bila pilihan pemohon yang menentukan kolom belum diisi
   * @param totalBobot jumlah bobot kolom terpilih (persen)
   * @param jumlahHasil jumlah hasil indikator yang sudah ada skalanya
   * @param skor min(5, jumlahHasil); untuk Collateral sudah dikurangi faktor pihak lain
   * @param lengkap semua indikator berbobot &gt; 0 sudah punya skala
   */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record AspekHasil(
      Aspek5C aspek,
      KolomBobot kolomBobot,
      List<IndikatorHasil> indikator,
      BigDecimal totalBobot,
      BigDecimal jumlahHasil,
      BigDecimal skor,
      boolean lengkap) {}

  /**
   * @param bobot persen kolom terpilih (null bila kolom belum diketahui)
   * @param nilaiAcuan rasio pembentuk skala otomatis (Pertumbuhan Aset, NPM, ISCR, DSCR, Rasio
   *     Agunan); null untuk MANUAL dan JENIS_AGUNAN
   * @param statusAcuan status data indikator otomatis; null untuk MANUAL
   */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record IndikatorHasil(
      String label,
      TipeIndikator tipe,
      BigDecimal bobot,
      BigDecimal nilaiAcuan,
      StatusRasio statusAcuan,
      Integer skala,
      BigDecimal hasil,
      String keterangan) {}

  /**
   * @param nilaiAgunan nilai likuidasi
   * @param subtotal min(5, jumlah hasil indikator) sebelum faktor pengurang
   * @param skor subtotal − subtotal × faktorPengurangPersen
   */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record CollateralDetailHasil(
      String jenisAgunan,
      Integer skalaJenisAgunan,
      BigDecimal nilaiAgunan,
      BigDecimal usulanPlafon,
      BigDecimal rasioAgunan,
      BigDecimal subtotal,
      boolean milikPihakLain,
      BigDecimal faktorPengurangPersen,
      BigDecimal nilaiPengurang,
      BigDecimal skor) {}

  /**
   * @param kategoriSkor pita dari totalSkor
   * @param overrideCollateral true bila Non KTA dan skor Collateral &lt; minimum
   * @param kategoriAkhir kesimpulan akhir (Tidak layak bila override)
   * @param kesimpulan label kategoriAkhir, mis. "Tidak layak"
   * @param kalimatKesimpulan kalimat lengkap untuk laporan
   */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record RekapHasil(
      SkemaKredit skemaKredit,
      Pekerjaan pekerjaan,
      List<RekapBarisHasil> baris,
      BigDecimal totalBobot,
      BigDecimal totalSkor,
      KategoriKelayakan kategoriSkor,
      BigDecimal minimumCollateral,
      boolean overrideCollateral,
      KategoriKelayakan kategoriAkhir,
      String kesimpulan,
      String kalimatKesimpulan,
      boolean lengkap) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record RekapBarisHasil(
      Aspek5C aspek, String label, BigDecimal bobot, BigDecimal skor, BigDecimal hasil) {}
}
