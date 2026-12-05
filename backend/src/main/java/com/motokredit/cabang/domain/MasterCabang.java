package com.motokredit.cabang.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "master_cabang")
public class MasterCabang {

  @Id
  @Column(name = "kode_cabang", length = 3, nullable = false)
  private String kodeCabang;

  @Column(length = 128)
  private String nama;

  @Column(length = 128)
  private String pengurus;

  @Column(name = "no_sk_pengurus", length = 64)
  private String noSkPengurus;

  @Column(name = "telp_kantor", length = 100)
  private String telpKantor;

  @Column(length = 300)
  private String alamat;

  @Column(nullable = false)
  private boolean aktif = false;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  protected MasterCabang() {}

  public MasterCabang(String kodeCabang, String nama, boolean aktif) {
    this.kodeCabang = kodeCabang;
    this.nama = nama;
    this.aktif = aktif;
  }

  public String getKodeCabang() {
    return kodeCabang;
  }

  public String getNama() {
    return nama;
  }

  public void setNama(String nama) {
    this.nama = nama;
  }

  public String getPengurus() {
    return pengurus;
  }

  public void setPengurus(String pengurus) {
    this.pengurus = pengurus;
  }

  public String getNoSkPengurus() {
    return noSkPengurus;
  }

  public void setNoSkPengurus(String noSkPengurus) {
    this.noSkPengurus = noSkPengurus;
  }

  public String getTelpKantor() {
    return telpKantor;
  }

  public void setTelpKantor(String telpKantor) {
    this.telpKantor = telpKantor;
  }

  public String getAlamat() {
    return alamat;
  }

  public void setAlamat(String alamat) {
    this.alamat = alamat;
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
