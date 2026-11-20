package com.motokredit.pembukuan.persediaan.domain;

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
@Table(name = "transaksi_persediaan")
public class TransaksiPersediaan {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "jenis", nullable = false, length = 32)
  private String jenis;

  @Column(name = "status", nullable = false, length = 32)
  private String status = PersediaanStatus.AKTIF;

  @Column(name = "user_transaksi_id", nullable = false)
  private Long userTransaksiId;

  @Column(name = "kode_cabang", nullable = false, length = 8)
  private String kodeCabang = "001";

  @Column(name = "harga", nullable = false, precision = 18, scale = 2)
  private BigDecimal harga;

  @Column(name = "coa_debet_id", nullable = false)
  private Long coaDebetId;

  @Column(name = "coa_kredit_id", nullable = false)
  private Long coaKreditId;

  @Column(name = "master_parent_coa_id", nullable = false)
  private Long masterParentCoaId;

  @Column(name = "journal_entry_id")
  private Long journalEntryId;

  @Column(name = "tanggal_set", nullable = false)
  private LocalDate tanggalSet;

  @Column(name = "jenis_kendaraan", length = 64)
  private String jenisKendaraan;

  @Column(name = "merk", length = 64)
  private String merk;

  @Column(name = "tipe", length = 64)
  private String tipe;

  @Column(name = "tahun_pembuatan")
  private Integer tahunPembuatan;

  @Column(name = "nomor_polisi", length = 32)
  private String nomorPolisi;

  @Column(name = "nomor_mesin", length = 64)
  private String nomorMesin;

  @Column(name = "nomor_rangka", length = 64)
  private String nomorRangka;

  @Column(name = "warna", length = 64)
  private String warna;

  @Column(name = "stnk_nomor", length = 64)
  private String stnkNomor;

  @Column(name = "stnk_berlaku_mulai")
  private LocalDate stnkBerlakuMulai;

  @Column(name = "stnk_berlaku_sampai")
  private LocalDate stnkBerlakuSampai;

  @Column(name = "bpkb_atas_nama")
  private String bpkbAtasNama;

  @Column(name = "bpkb_nomor", length = 64)
  private String bpkbNomor;

  @Column(name = "bpkb_tanggal_dikeluarkan")
  private LocalDate bpkbTanggalDikeluarkan;

  @Column(name = "bpkb_pemilik")
  private String bpkbPemilik;

  @Column(name = "keterangan")
  private String keterangan;

  @Column(name = "nama")
  private String nama;

  @Column(name = "kuantitas")
  private Integer kuantitas;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getId() {
    return id;
  }

  public String getJenis() {
    return jenis;
  }

  public void setJenis(String jenis) {
    this.jenis = jenis;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public Long getUserTransaksiId() {
    return userTransaksiId;
  }

  public void setUserTransaksiId(Long userTransaksiId) {
    this.userTransaksiId = userTransaksiId;
  }

  public String getKodeCabang() {
    return kodeCabang;
  }

  public void setKodeCabang(String kodeCabang) {
    this.kodeCabang = kodeCabang;
  }

  public BigDecimal getHarga() {
    return harga;
  }

  public void setHarga(BigDecimal harga) {
    this.harga = harga;
  }

  public Long getCoaDebetId() {
    return coaDebetId;
  }

  public void setCoaDebetId(Long coaDebetId) {
    this.coaDebetId = coaDebetId;
  }

  public Long getCoaKreditId() {
    return coaKreditId;
  }

  public void setCoaKreditId(Long coaKreditId) {
    this.coaKreditId = coaKreditId;
  }

  public Long getMasterParentCoaId() {
    return masterParentCoaId;
  }

  public void setMasterParentCoaId(Long masterParentCoaId) {
    this.masterParentCoaId = masterParentCoaId;
  }

  public Long getJournalEntryId() {
    return journalEntryId;
  }

  public void setJournalEntryId(Long journalEntryId) {
    this.journalEntryId = journalEntryId;
  }

  public LocalDate getTanggalSet() {
    return tanggalSet;
  }

  public void setTanggalSet(LocalDate tanggalSet) {
    this.tanggalSet = tanggalSet;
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

  public String getKeterangan() {
    return keterangan;
  }

  public void setKeterangan(String keterangan) {
    this.keterangan = keterangan;
  }

  public String getNama() {
    return nama;
  }

  public void setNama(String nama) {
    this.nama = nama;
  }

  public Integer getKuantitas() {
    return kuantitas;
  }

  public void setKuantitas(Integer kuantitas) {
    this.kuantitas = kuantitas;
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
