package com.motokredit.scoring.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.List;

/**
 * Semua isian analis (jsonb {@code scoring_kredit.input}). Field boleh null selama Draft.
 *
 * <p>Daftar indikator per aspek ({@code character} … {@code collateral}) sejajar index dengan
 * daftar indikator di parameter snapshot. Persen diisi sebagai angka persen (70 = 70%).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ScoringInput(
    DataPemohonInput dataPemohon,
    NilaiAgunanInput nilaiAgunan,
    KonsumsiInput konsumsi,
    KeuanganInput keuangan,
    List<IndikatorInput> character,
    List<IndikatorInput> capacity,
    List<IndikatorInput> capital,
    List<IndikatorInput> condition,
    List<IndikatorInput> collateral) {

  public static final int MAKS_SUMBER_HARGA = 3;
  public static final int MAKS_FAKTOR = 6;
  public static final int MAKS_POS_DANA = 10;

  public List<IndikatorInput> indikator(Aspek5C aspek) {
    List<IndikatorInput> list =
        switch (aspek) {
          case CHARACTER -> character;
          case CAPACITY -> capacity;
          case CAPITAL -> capital;
          case CONDITION -> condition;
          case COLLATERAL -> collateral;
        };
    return list == null ? List.of() : list;
  }

  /** @param jenisKredit selalu KONSUMSI di versi ini; null dibaca KONSUMSI */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record DataPemohonInput(
      String namaPemohon,
      Pekerjaan pekerjaan,
      JenisPemohon jenisPemohon,
      JenisKredit jenisKredit,
      BigDecimal nominalPermohonan,
      String jenisAgunan,
      KepemilikanAgunan kepemilikanAgunan,
      SkemaKredit skemaKredit) {}

  /** @param nilaiLikuidasiPersen null = pakai default parameter */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record NilaiAgunanInput(
      String namaAgunan,
      String merek,
      Integer tahunPembuatan,
      String peruntukan,
      List<SumberHargaInput> sumberHarga,
      List<FaktorInput> faktorPengurang,
      List<FaktorInput> faktorPenambah,
      BigDecimal nilaiLikuidasiPersen) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record SumberHargaInput(String namaSumber, BigDecimal harga) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record FaktorInput(String label, String penjelasan, BigDecimal persen) {}

  /**
   * @param danaTersediaPersen null = pakai default parameter
   * @param jangkaWaktuBulan null = pakai default parameter
   * @param sukuBungaFlatPerBulanPersen null = pakai default parameter
   * @param usulanPlafonOverride true = {@code usulanPlafon} diisi analis; false = dihitung
   * @param usulanPlafon hanya dibaca bila {@code usulanPlafonOverride} true
   */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record KonsumsiInput(
      List<PosDanaInput> penghasilan,
      List<PosDanaInput> pengeluaran,
      BigDecimal danaTersediaPersen,
      Integer jangkaWaktuBulan,
      BigDecimal sukuBungaFlatPerBulanPersen,
      boolean usulanPlafonOverride,
      BigDecimal usulanPlafon) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record PosDanaInput(String label, BigDecimal jumlah) {}

  /**
   * Data keuangan untuk indikator otomatis Capacity.
   *
   * @param tahunData tahun t; {@code tahunLalu} = t-1
   */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record KeuanganInput(
      Integer tahunData, KeuanganTahunInput tahunIni, KeuanganTahunInput tahunLalu) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record KeuanganTahunInput(
      BigDecimal jumlahAset,
      BigDecimal totalPendapatan,
      BigDecimal labaOperasional,
      BigDecimal labaBersih,
      BigDecimal angsuranPokok12Bulan,
      BigDecimal kewajibanBunga12Bulan) {}

  /** @param skala 1–5; diabaikan untuk indikator otomatis */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record IndikatorInput(Integer skala, String keterangan) {}
}
