package com.motokredit.master.coa.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "chart_of_accounts")
public class ChartOfAccount {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 6)
  private String kode;

  @Column(nullable = false, length = 128)
  private String nama;

  @Column(length = 255)
  private String keterangan;

  @Column(nullable = false)
  private short level;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "parent_id")
  private ChartOfAccount parent;

  @Column(name = "is_root_locked", nullable = false)
  private boolean rootLocked = false;

  @Column(name = "is_amortisasi", nullable = false)
  private boolean amortisasi = false;

  /** Singleton leaf: Laba / Rugi Tahun Berjalan (hasil pendapatan − beban). */
  @Column(name = "is_coa_laba_rugi", nullable = false)
  private boolean coaLabaRugi = false;

  /** Singleton leaf: Laba / Rugi Tahun Lalu. */
  @Column(name = "is_coa_laba_rugi_tahun_lalu", nullable = false)
  private boolean coaLabaRugiTahunLalu = false;

  /**
   * Leaf-only: transaksi tetap boleh diposting menjadi jurnal meski saldo akun ini 0 atau tidak
   * cukup (saldo nature boleh negatif).
   */
  @Column(name = "is_transaksi_saldo_nol", nullable = false)
  private boolean transaksiSaldoNol = false;

  /** Leaf-only: Rekening Antar Kantor (Cabang §3). Tidak mewarisi. */
  @Column(name = "is_rak", nullable = false)
  private boolean rak = false;

  /** Singleton leaf: Kas Khasanah. Satu leaf untuk semua cabang. */
  @Column(name = "is_khasanah", nullable = false)
  private boolean khasanah = false;

  /** Unit yang di-bind ke leaf RAK ini (`001`, `002`, …). Null jika bukan RAK. */
  @Column(name = "rak_kode_cabang", length = 3)
  private String rakKodeCabang;

  @Column(name = "used_flag", nullable = false)
  private boolean usedFlag = false;

  @Column(name = "is_aktif", nullable = false)
  private boolean aktif = true;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getId() {
    return id;
  }

  public String getKode() {
    return kode;
  }

  public void setKode(String kode) {
    this.kode = kode;
  }

  public String getNama() {
    return nama;
  }

  public void setNama(String nama) {
    this.nama = nama;
  }

  public String getKeterangan() {
    return keterangan;
  }

  public void setKeterangan(String keterangan) {
    this.keterangan = keterangan;
  }

  public short getLevel() {
    return level;
  }

  public void setLevel(short level) {
    this.level = level;
  }

  public ChartOfAccount getParent() {
    return parent;
  }

  public void setParent(ChartOfAccount parent) {
    this.parent = parent;
  }

  public boolean isRootLocked() {
    return rootLocked;
  }

  public void setRootLocked(boolean rootLocked) {
    this.rootLocked = rootLocked;
  }

  public boolean isAmortisasi() {
    return amortisasi;
  }

  public void setAmortisasi(boolean amortisasi) {
    this.amortisasi = amortisasi;
  }

  public boolean isCoaLabaRugi() {
    return coaLabaRugi;
  }

  public void setCoaLabaRugi(boolean coaLabaRugi) {
    this.coaLabaRugi = coaLabaRugi;
  }

  public boolean isCoaLabaRugiTahunLalu() {
    return coaLabaRugiTahunLalu;
  }

  public void setCoaLabaRugiTahunLalu(boolean coaLabaRugiTahunLalu) {
    this.coaLabaRugiTahunLalu = coaLabaRugiTahunLalu;
  }

  public boolean isTransaksiSaldoNol() {
    return transaksiSaldoNol;
  }

  public void setTransaksiSaldoNol(boolean transaksiSaldoNol) {
    this.transaksiSaldoNol = transaksiSaldoNol;
  }

  public boolean isRak() {
    return rak;
  }

  public void setRak(boolean rak) {
    this.rak = rak;
  }

  public boolean isKhasanah() {
    return khasanah;
  }

  public void setKhasanah(boolean khasanah) {
    this.khasanah = khasanah;
  }

  public String getRakKodeCabang() {
    return rakKodeCabang;
  }

  public void setRakKodeCabang(String rakKodeCabang) {
    this.rakKodeCabang = rakKodeCabang;
  }

  public boolean isUsedFlag() {
    return usedFlag;
  }

  public void setUsedFlag(boolean usedFlag) {
    this.usedFlag = usedFlag;
  }

  public boolean isAktif() {
    return aktif;
  }

  public void setAktif(boolean aktif) {
    this.aktif = aktif;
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
