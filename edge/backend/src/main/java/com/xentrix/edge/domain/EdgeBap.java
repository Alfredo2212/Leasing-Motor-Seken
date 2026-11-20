package com.xentrix.edge.domain;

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
@Table(name = "edge_bap")
public class EdgeBap {

  public static final String SYNC_SUBMITTED = "SUBMITTED";
  public static final String SYNC_IMPORTED = "IMPORTED";
  public static final String SYNC_IMPORT_FAILED = "IMPORT_FAILED";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "core_user_id", nullable = false)
  private Long coreUserId;

  @Column(name = "nama_debitur", nullable = false, length = 160)
  private String namaDebitur;

  @Column(name = "jenis_kendaraan", length = 64)
  private String jenisKendaraan;

  @Column(length = 64)
  private String merk;

  @Column(name = "tipe", length = 64)
  private String type;

  @Column(name = "tahun_pembuatan", length = 16)
  private String tahunPembuatan;

  @Column(name = "nomor_polisi", length = 32)
  private String nomorPolisi;

  @Column(name = "nomor_mesin", length = 64)
  private String nomorMesin;

  @Column(name = "nomor_rangka", length = 64)
  private String nomorRangka;

  @Column(length = 32)
  private String warna;

  @Column(name = "nomor_stnk", length = 64)
  private String nomorStnk;

  @Column(name = "tanggal_berlaku_stnk_mulai")
  private LocalDate tanggalBerlakuStnkMulai;

  @Column(name = "tanggal_berlaku_stnk_akhir")
  private LocalDate tanggalBerlakuStnkAkhir;

  @Column(name = "bpkb_atas_nama", length = 160)
  private String bpkbAtasNama;

  @Column(name = "bpkb_nomor", length = 64)
  private String bpkbNomor;

  @Column(name = "bpkb_tanggal_dikeluarkan")
  private LocalDate bpkbTanggalDikeluarkan;

  @Column(length = 160)
  private String pemilik;

  @Column(name = "nilai_taksasi_harga_pasar", precision = 18, scale = 2)
  private BigDecimal nilaiTaksasiHargaPasar;

  @Column(name = "nilai_taksasi_internet", precision = 18, scale = 2)
  private BigDecimal nilaiTaksasiInternet;

  @Column(name = "nilai_taksasi_showroom", precision = 18, scale = 2)
  private BigDecimal nilaiTaksasiShowroom;

  @Column(name = "nama_showroom", length = 160)
  private String namaShowroom;

  @Column(name = "nilai_taksasi_penjual", precision = 18, scale = 2)
  private BigDecimal nilaiTaksasiPenjual;

  @Column(name = "keterangan_lainnya")
  private String keteranganLainnya;

  @Column(name = "submitted_at", nullable = false)
  private Instant submittedAt;

  @Column(name = "sync_status", nullable = false, length = 32)
  private String syncStatus = SYNC_SUBMITTED;

  @Column(name = "auto_retry_count", nullable = false)
  private int autoRetryCount = 0;

  protected EdgeBap() {}

  public EdgeBap(Long coreUserId, String namaDebitur, Instant submittedAt) {
    this.coreUserId = coreUserId;
    this.namaDebitur = namaDebitur;
    this.submittedAt = submittedAt;
  }

  public Long getId() {
    return id;
  }

  public Long getCoreUserId() {
    return coreUserId;
  }

  public String getNamaDebitur() {
    return namaDebitur;
  }

  public void setNamaDebitur(String namaDebitur) {
    this.namaDebitur = namaDebitur;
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

  public String getType() {
    return type;
  }

  public void setType(String type) {
    this.type = type;
  }

  public String getTahunPembuatan() {
    return tahunPembuatan;
  }

  public void setTahunPembuatan(String tahunPembuatan) {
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

  public String getNomorStnk() {
    return nomorStnk;
  }

  public void setNomorStnk(String nomorStnk) {
    this.nomorStnk = nomorStnk;
  }

  public LocalDate getTanggalBerlakuStnkMulai() {
    return tanggalBerlakuStnkMulai;
  }

  public void setTanggalBerlakuStnkMulai(LocalDate tanggalBerlakuStnkMulai) {
    this.tanggalBerlakuStnkMulai = tanggalBerlakuStnkMulai;
  }

  public LocalDate getTanggalBerlakuStnkAkhir() {
    return tanggalBerlakuStnkAkhir;
  }

  public void setTanggalBerlakuStnkAkhir(LocalDate tanggalBerlakuStnkAkhir) {
    this.tanggalBerlakuStnkAkhir = tanggalBerlakuStnkAkhir;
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

  public String getPemilik() {
    return pemilik;
  }

  public void setPemilik(String pemilik) {
    this.pemilik = pemilik;
  }

  public BigDecimal getNilaiTaksasiHargaPasar() {
    return nilaiTaksasiHargaPasar;
  }

  public void setNilaiTaksasiHargaPasar(BigDecimal nilaiTaksasiHargaPasar) {
    this.nilaiTaksasiHargaPasar = nilaiTaksasiHargaPasar;
  }

  public BigDecimal getNilaiTaksasiInternet() {
    return nilaiTaksasiInternet;
  }

  public void setNilaiTaksasiInternet(BigDecimal nilaiTaksasiInternet) {
    this.nilaiTaksasiInternet = nilaiTaksasiInternet;
  }

  public BigDecimal getNilaiTaksasiShowroom() {
    return nilaiTaksasiShowroom;
  }

  public void setNilaiTaksasiShowroom(BigDecimal nilaiTaksasiShowroom) {
    this.nilaiTaksasiShowroom = nilaiTaksasiShowroom;
  }

  public String getNamaShowroom() {
    return namaShowroom;
  }

  public void setNamaShowroom(String namaShowroom) {
    this.namaShowroom = namaShowroom;
  }

  public BigDecimal getNilaiTaksasiPenjual() {
    return nilaiTaksasiPenjual;
  }

  public void setNilaiTaksasiPenjual(BigDecimal nilaiTaksasiPenjual) {
    this.nilaiTaksasiPenjual = nilaiTaksasiPenjual;
  }

  public String getKeteranganLainnya() {
    return keteranganLainnya;
  }

  public void setKeteranganLainnya(String keteranganLainnya) {
    this.keteranganLainnya = keteranganLainnya;
  }

  public Instant getSubmittedAt() {
    return submittedAt;
  }

  public String getSyncStatus() {
    return syncStatus;
  }

  public void setSyncStatus(String syncStatus) {
    this.syncStatus = syncStatus;
  }

  public int getAutoRetryCount() {
    return autoRetryCount;
  }

  public void setAutoRetryCount(int autoRetryCount) {
    this.autoRetryCount = autoRetryCount;
  }
}
