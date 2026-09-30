package com.motokredit.agunan.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "agunan")
public class Agunan {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "loan_contract_id")
  private Long loanContractId;

  /** DRAFT = simpan partial; COMPLETE = final (wajib terikat kredit). */
  @Column(nullable = false, length = 16)
  private String status = AgunanStatus.DRAFT;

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

  @Column(length = 64)
  private String warna;

  @Column(name = "stnk_nomor", length = 64)
  private String stnkNomor;

  @Column(name = "stnk_berlaku_mulai")
  private LocalDate stnkBerlakuMulai;

  @Column(name = "stnk_berlaku_sampai")
  private LocalDate stnkBerlakuSampai;

  @Column(name = "bpkb_atas_nama", length = 255)
  private String bpkbAtasNama;

  @Column(name = "bpkb_nomor", length = 64)
  private String bpkbNomor;

  @Column(name = "bpkb_tanggal_dikeluarkan")
  private LocalDate bpkbTanggalDikeluarkan;

  @Column(name = "bpkb_pemilik", length = 255)
  private String bpkbPemilik;

  @Column(name = "nilai_taksasi", precision = 18, scale = 2)
  private BigDecimal nilaiTaksasi;

  @Column(columnDefinition = "TEXT")
  private String keterangan;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getId() {
    return id;
  }

  public Long getLoanContractId() {
    return loanContractId;
  }

  public void setLoanContractId(Long loanContractId) {
    this.loanContractId = loanContractId;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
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

  public String getWarna() {
    return warna;
  }

  public void setWarna(String warna) {
    this.warna = warna;
  }

  public String getStnkNomor() {
    return stnkNomor;
  }

  public void setStnkNomor(String stnkNomor) {
    this.stnkNomor = stnkNomor;
  }

  public LocalDate getStnkBerlakuMulai() {
    return stnkBerlakuMulai;
  }

  public void setStnkBerlakuMulai(LocalDate stnkBerlakuMulai) {
    this.stnkBerlakuMulai = stnkBerlakuMulai;
  }

  public LocalDate getStnkBerlakuSampai() {
    return stnkBerlakuSampai;
  }

  public void setStnkBerlakuSampai(LocalDate stnkBerlakuSampai) {
    this.stnkBerlakuSampai = stnkBerlakuSampai;
  }

  public String getBpkbAtasNama() {
    return bpkbAtasNama;
  }

  public void setBpkbAtasNama(String bpkbAtasNama) {
    this.bpkbAtasNama = bpkbAtasNama;
  }

  public String getBpkbNomor() {
    return bpkbNomor;
  }

  public void setBpkbNomor(String bpkbNomor) {
    this.bpkbNomor = bpkbNomor;
  }

  public LocalDate getBpkbTanggalDikeluarkan() {
    return bpkbTanggalDikeluarkan;
  }

  public void setBpkbTanggalDikeluarkan(LocalDate bpkbTanggalDikeluarkan) {
    this.bpkbTanggalDikeluarkan = bpkbTanggalDikeluarkan;
  }

  public String getBpkbPemilik() {
    return bpkbPemilik;
  }

  public void setBpkbPemilik(String bpkbPemilik) {
    this.bpkbPemilik = bpkbPemilik;
  }

  public BigDecimal getNilaiTaksasi() {
    return nilaiTaksasi;
  }

  public void setNilaiTaksasi(BigDecimal nilaiTaksasi) {
    this.nilaiTaksasi = nilaiTaksasi;
  }

  public String getKeterangan() {
    return keterangan;
  }

  public void setKeterangan(String keterangan) {
    this.keterangan = keterangan;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
