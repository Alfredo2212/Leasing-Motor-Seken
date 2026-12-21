package com.motokredit.transaksi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

/** Qty pecahan Kas Kasanah per cabang. Unik (kode_cabang, denominasi_id). Qty >= 0. */
@Entity
@Table(
    name = "kas_kasanah_denominasi_stok",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_kas_kasanah_denominasi_stok",
            columnNames = {"kode_cabang", "denominasi_id"}))
public class KasKasanahDenominasiStok {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "kode_cabang", nullable = false, length = 3)
  private String kodeCabang;

  @Column(name = "denominasi_id", nullable = false)
  private Long denominasiId;

  @Column(nullable = false)
  private int qty = 0;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getId() {
    return id;
  }

  public String getKodeCabang() {
    return kodeCabang;
  }

  public void setKodeCabang(String kodeCabang) {
    this.kodeCabang = kodeCabang;
  }

  public Long getDenominasiId() {
    return denominasiId;
  }

  public void setDenominasiId(Long denominasiId) {
    this.denominasiId = denominasiId;
  }

  public int getQty() {
    return qty;
  }

  public void setQty(int qty) {
    this.qty = qty;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
