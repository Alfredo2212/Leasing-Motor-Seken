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
