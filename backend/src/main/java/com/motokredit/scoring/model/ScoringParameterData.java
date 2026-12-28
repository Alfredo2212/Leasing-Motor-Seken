package com.motokredit.scoring.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Parameter Scoring global (jsonb {@code scoring_parameter.data}) dan salinannya per scoring
 * ({@code scoring_kredit.parameter_snapshot}).
 *
 * <p>Semua persen disimpan sebagai angka persen (40 = 40%). Ambang Pertumbuhan Aset dan NPM dalam
 * persen; ambang ISCR, DSCR dan rasio agunan dalam "kali".
 *
 * @param ambangRasioAgunan 4 batas naik: rasio &lt; [0] skala 1, &lt; [1] skala 2, &lt; [2] skala 3,
 *     &lt; [3] skala 4, selain itu 5
 * @param batasAtasKategori 5 batas atas naik untuk Tidak layak … Sangat layak
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ScoringParameterData(
    List<IndikatorParameter> character,
    List<IndikatorParameter> capacity,
    List<IndikatorParameter> capital,
    List<IndikatorParameter> condition,
    List<IndikatorParameter> collateral,
    AmbangCapacity ambangCapacity,
    List<BigDecimal> ambangRasioAgunan,
    List<JenisAgunanParameter> jenisAgunan,
    BobotRekap bobotRekap,
    List<BigDecimal> batasAtasKategori,
    BigDecimal minimumCollateral,
    BigDecimal faktorPengurangPihakLainPersen,
    DefaultInput defaultInput) {

  public List<IndikatorParameter> indikator(Aspek5C aspek) {
    List<IndikatorParameter> list =
        switch (aspek) {
          case CHARACTER -> character;
          case CAPACITY -> capacity;
          case CAPITAL -> capital;
          case CONDITION -> condition;
          case COLLATERAL -> collateral;
        };
    return list == null ? List.of() : list;
  }

  /** @param bobot persen per kolom; kunci harus sama dengan {@link Aspek5C#kolomBobot()} */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record IndikatorParameter(
      String label, TipeIndikator tipe, Map<KolomBobot, BigDecimal> bobot) {

    /** Bobot persen kolom ini; 0 bila kolom tidak diisi. */
    public BigDecimal bobotKolom(KolomBobot kolom) {
      if (kolom == null || bobot == null) {
        return BigDecimal.ZERO;
      }
      BigDecimal v = bobot.get(kolom);
      return v == null ? BigDecimal.ZERO : v;
    }
  }

  /** Masing-masing 4 ambang naik; skala 5 bila &gt; [3], 4 bila &gt; [2], …, selain itu 1. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record AmbangCapacity(
      List<BigDecimal> pertumbuhanAsetPersen,
      List<BigDecimal> npmPersen,
      List<BigDecimal> iscr,
      List<BigDecimal> dscr) {

    public List<BigDecimal> untuk(TipeIndikator tipe) {
      return switch (tipe) {
        case PERTUMBUHAN_ASET -> pertumbuhanAsetPersen;
        case NPM -> npmPersen;
        case ISCR -> iscr;
        case DSCR -> dscr;
        default -> null;
      };
    }
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record JenisAgunanParameter(String nama, Integer skala) {}

  /** Bobot Rekap 5C (persen) untuk satu kombinasi Skema Kredit × Pekerjaan. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record BobotAspek(
      BigDecimal character,
      BigDecimal capacity,
      BigDecimal capital,
      BigDecimal condition,
      BigDecimal collateral) {

    public BigDecimal untuk(Aspek5C aspek) {
      return switch (aspek) {
        case CHARACTER -> character;
        case CAPACITY -> capacity;
        case CAPITAL -> capital;
        case CONDITION -> condition;
        case COLLATERAL -> collateral;
      };
    }
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record BobotRekap(
      BobotAspek ktaPengusaha,
      BobotAspek ktaNonPengusaha,
      BobotAspek nonKtaPengusaha,
      BobotAspek nonKtaNonPengusaha) {

    /** null bila skema atau pekerjaan belum dipilih. */
    public BobotAspek untuk(SkemaKredit skema, Pekerjaan pekerjaan) {
      if (skema == null || pekerjaan == null) {
        return null;
      }
      boolean pengusaha = pekerjaan == Pekerjaan.PENGUSAHA;
      if (skema == SkemaKredit.KTA) {
        return pengusaha ? ktaPengusaha : ktaNonPengusaha;
      }
      return pengusaha ? nonKtaPengusaha : nonKtaNonPengusaha;
    }
  }

  /** Nilai awal input scoring baru (dan pengganti bila input dikosongkan). */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record DefaultInput(
      BigDecimal nilaiLikuidasiPersen,
      BigDecimal danaTersediaPersen,
      Integer jangkaWaktuBulan,
      BigDecimal sukuBungaFlatPerBulanPersen) {}
}
