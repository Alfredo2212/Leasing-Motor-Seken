package com.motokredit.eod.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;

/** Snapshot posisi pecahan Kas Kasanah per cabang pada tanggal bisnis yang ditutup EOD. */
@Entity
@Table(
    name = "kas_kasanah_denominasi_eod_snapshots",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_kas_kasanah_denominasi_eod_snap",
            columnNames = {"business_date", "kode_cabang", "pecahan"}))
public class KasKasanahDenominasiEodSnapshot {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "business_date", nullable = false)
  private LocalDate businessDate;

  @Column(name = "kode_cabang", nullable = false, length = 3)
  private String kodeCabang;

  @Column(nullable = false)
  private int pecahan;

  @Column(nullable = false)
  private int qty;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  public Long getId() {
    return id;
  }

  public LocalDate getBusinessDate() {
    return businessDate;
  }

  public void setBusinessDate(LocalDate businessDate) {
    this.businessDate = businessDate;
  }

  public String getKodeCabang() {
    return kodeCabang;
  }

  public void setKodeCabang(String kodeCabang) {
    this.kodeCabang = kodeCabang;
  }

  public int getPecahan() {
    return pecahan;
  }

  public void setPecahan(int pecahan) {
    this.pecahan = pecahan;
  }

  public int getQty() {
    return qty;
  }

  public void setQty(int qty) {
    this.qty = qty;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
