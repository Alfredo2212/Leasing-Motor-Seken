package com.motokredit.bap.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
    name = "bap_records",
    uniqueConstraints =
        @UniqueConstraint(name = "uq_bap_records_edge_id", columnNames = "bap_edge_id"))
public class BapRecord {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "bap_edge_id")
  private Long bapEdgeId;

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

  @Column(name = "imported_at", nullable = false)
  private Instant importedAt;

  @Column(nullable = false)
  private boolean aktif = true;

  @Column(name = "nomor_bap", length = 32)
  private String nomorBap;

  @Column(name = "nomor_tahun")
  private Integer nomorTahun;

  @Column(name = "nomor_urut")
  private Integer nomorUrut;

  @Column(name = "dicetak_at")
  private Instant dicetakAt;

  protected BapRecord() {}

  public BapRecord(Long bapEdgeId, Long coreUserId, String namaDebitur, Instant submittedAt) {
    this.bapEdgeId = bapEdgeId;
    this.coreUserId = coreUserId;
    this.namaDebitur = namaDebitur;
    this.submittedAt = submittedAt;
    this.importedAt = Instant.now();
  }

  public Long getId() {
    return id;
  }

  public Long getBapEdgeId() {
    return bapEdgeId;
  }

  public Long getCoreUserId() {
    return coreUserId;
  }

  public String getNamaDebitur() {
    return namaDebitur;
  }

  public void setJenisKendaraan(String jenisKendaraan) {
    this.jenisKendaraan = jenisKendaraan;
  }

  public void setMerk(String merk) {
    this.merk = merk;
  }

  public void setType(String type) {
    this.type = type;
  }

  public void setTahunPembuatan(String tahunPembuatan) {
    this.tahunPembuatan = tahunPembuatan;
  }

  public void setNomorPolisi(String nomorPolisi) {
    this.nomorPolisi = nomorPolisi;
  }

  public void setNomorMesin(String nomorMesin) {
    this.nomorMesin = nomorMesin;
  }

  public void setNomorRangka(String nomorRangka) {
    this.nomorRangka = nomorRangka;
  }

  public void setWarna(String warna) {
    this.warna = warna;
  }

  public void setNomorStnk(String nomorStnk) {
    this.nomorStnk = nomorStnk;
  }

  public void setTanggalBerlakuStnkMulai(LocalDate tanggalBerlakuStnkMulai) {
    this.tanggalBerlakuStnkMulai = tanggalBerlakuStnkMulai;
  }

  public void setTanggalBerlakuStnkAkhir(LocalDate tanggalBerlakuStnkAkhir) {
    this.tanggalBerlakuStnkAkhir = tanggalBerlakuStnkAkhir;
  }

  public void setBpkbAtasNama(String bpkbAtasNama) {
    this.bpkbAtasNama = bpkbAtasNama;
  }

  public void setBpkbNomor(String bpkbNomor) {
    this.bpkbNomor = bpkbNomor;
  }

  public void setBpkbTanggalDikeluarkan(LocalDate bpkbTanggalDikeluarkan) {
    this.bpkbTanggalDikeluarkan = bpkbTanggalDikeluarkan;
  }

  public void setPemilik(String pemilik) {
    this.pemilik = pemilik;
  }

  public void setNilaiTaksasiHargaPasar(BigDecimal nilaiTaksasiHargaPasar) {
    this.nilaiTaksasiHargaPasar = nilaiTaksasiHargaPasar;
  }

  public void setNilaiTaksasiInternet(BigDecimal nilaiTaksasiInternet) {
    this.nilaiTaksasiInternet = nilaiTaksasiInternet;
  }

  public void setNilaiTaksasiShowroom(BigDecimal nilaiTaksasiShowroom) {
    this.nilaiTaksasiShowroom = nilaiTaksasiShowroom;
  }

  public void setNamaShowroom(String namaShowroom) {
    this.namaShowroom = namaShowroom;
  }

  public void setNilaiTaksasiPenjual(BigDecimal nilaiTaksasiPenjual) {
    this.nilaiTaksasiPenjual = nilaiTaksasiPenjual;
  }

  public void setKeteranganLainnya(String keteranganLainnya) {
    this.keteranganLainnya = keteranganLainnya;
  }

  public Instant getSubmittedAt() {
    return submittedAt;
  }

  public Instant getImportedAt() {
    return importedAt;
  }

  public boolean isAktif() {
    return aktif;
  }

  public void setAktif(boolean aktif) {
    this.aktif = aktif;
  }

  public String getNomorBap() {
    return nomorBap;
  }

  public void setNomorBap(String nomorBap) {
    this.nomorBap = nomorBap;
  }

  public Integer getNomorTahun() {
    return nomorTahun;
  }

  public void setNomorTahun(Integer nomorTahun) {
    this.nomorTahun = nomorTahun;
  }

  public Integer getNomorUrut() {
    return nomorUrut;
  }

  public void setNomorUrut(Integer nomorUrut) {
    this.nomorUrut = nomorUrut;
  }

  public Instant getDicetakAt() {
    return dicetakAt;
  }

  public void setDicetakAt(Instant dicetakAt) {
    this.dicetakAt = dicetakAt;
  }

  public String getJenisKendaraan() {
    return jenisKendaraan;
  }

  public String getMerk() {
    return merk;
  }

  public String getType() {
    return type;
  }

  public String getTahunPembuatan() {
    return tahunPembuatan;
  }

  public String getNomorPolisi() {
    return nomorPolisi;
  }

  public String getNomorMesin() {
    return nomorMesin;
  }

  public String getNomorRangka() {
    return nomorRangka;
  }

  public String getWarna() {
    return warna;
  }

  public String getNomorStnk() {
    return nomorStnk;
  }

  public LocalDate getTanggalBerlakuStnkMulai() {
    return tanggalBerlakuStnkMulai;
  }

  public LocalDate getTanggalBerlakuStnkAkhir() {
    return tanggalBerlakuStnkAkhir;
  }

  public String getBpkbAtasNama() {
    return bpkbAtasNama;
  }

  public String getBpkbNomor() {
    return bpkbNomor;
  }

  public LocalDate getBpkbTanggalDikeluarkan() {
    return bpkbTanggalDikeluarkan;
  }

  public String getPemilik() {
    return pemilik;
  }

  public BigDecimal getNilaiTaksasiHargaPasar() {
    return nilaiTaksasiHargaPasar;
  }

  public BigDecimal getNilaiTaksasiInternet() {
    return nilaiTaksasiInternet;
  }

  public BigDecimal getNilaiTaksasiShowroom() {
    return nilaiTaksasiShowroom;
  }

  public String getNamaShowroom() {
    return namaShowroom;
  }

  public BigDecimal getNilaiTaksasiPenjual() {
    return nilaiTaksasiPenjual;
  }

  public String getKeteranganLainnya() {
    return keteranganLainnya;
  }

  public void setNamaDebitur(String namaDebitur) {
    this.namaDebitur = namaDebitur;
  }
}
