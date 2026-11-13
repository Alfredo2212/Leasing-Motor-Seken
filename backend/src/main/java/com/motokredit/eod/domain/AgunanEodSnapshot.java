package com.motokredit.eod.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Salinan agunan COMPLETE pada akhir EOD, sebelum tanggal bisnis maju. */
@Entity
@Table(name = "agunan_eod_snapshots")
public class AgunanEodSnapshot {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "eod_run_id", nullable = false)
  private Long eodRunId;

  @Column(name = "business_date", nullable = false)
  private LocalDate businessDate;

  @Column(name = "loan_contract_id", nullable = false)
  private Long loanContractId;

  @Column(name = "agunan_id", nullable = false)
  private Long agunanId;

  @Column(name = "jenis_kendaraan", length = 64)
  private String jenisKendaraan;

  @Column(length = 64)
  private String merk;

  @Column(length = 64)
  private String tipe;

  @Column(name = "tahun_pembuatan")
  private Integer tahunPembuatan;

  @Column(name = "nomor_polisi", length = 32)
  private String nomorPolisi;

  @Column(name = "nomor_mesin", length = 64)
  private String nomorMesin;

  @Column(name = "nomor_rangka", length = 64)
  private String nomorRangka;

  @Column(name = "nilai_taksasi", precision = 18, scale = 2)
  private BigDecimal nilaiTaksasi;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  public Long getId() {
    return id;
  }

  public Long getEodRunId() {
    return eodRunId;
  }

  public void setEodRunId(Long eodRunId) {
    this.eodRunId = eodRunId;
  }

  public LocalDate getBusinessDate() {
    return businessDate;
  }

  public void setBusinessDate(LocalDate businessDate) {
    this.businessDate = businessDate;
  }

  public Long getLoanContractId() {
    return loanContractId;
  }

  public void setLoanContractId(Long loanContractId) {
    this.loanContractId = loanContractId;
  }

  public Long getAgunanId() {
    return agunanId;
  }

  public void setAgunanId(Long agunanId) {
    this.agunanId = agunanId;
  }

  public String getJenisKendaraan() {
    return jenisKendaraan;
  }

  public void setJenisKendaraan(String jenisKendaraan) {
    this.jenisKendaraan = jenisKendaraan;
  }

  public String getMerk() {
    return merk;
  }

  public void setMerk(String merk) {
    this.merk = merk;
  }

  public String getTipe() {
    return tipe;
  }

  public void setTipe(String tipe) {
    this.tipe = tipe;
  }

  public Integer getTahunPembuatan() {
    return tahunPembuatan;
  }

  public void setTahunPembuatan(Integer tahunPembuatan) {
    this.tahunPembuatan = tahunPembuatan;
  }

  public String getNomorPolisi() {
    return nomorPolisi;
  }

  public void setNomorPolisi(String nomorPolisi) {
    this.nomorPolisi = nomorPolisi;
  }

  public String getNomorMesin() {
    return nomorMesin;
  }

  public void setNomorMesin(String nomorMesin) {
    this.nomorMesin = nomorMesin;
  }

  public String getNomorRangka() {
    return nomorRangka;
  }

  public void setNomorRangka(String nomorRangka) {
    this.nomorRangka = nomorRangka;
  }

  public BigDecimal getNilaiTaksasi() {
    return nilaiTaksasi;
  }

  public void setNilaiTaksasi(BigDecimal nilaiTaksasi) {
    this.nilaiTaksasi = nilaiTaksasi;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
