package com.motokredit.transaksi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Nilai pecahan Kas Kasanah — daftar GLOBAL, unik, integer rupiah > 0. */
@Entity
@Table(name = "kas_kasanah_denominasi")
public class KasKasanahDenominasi {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true)
  private int nilai;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  public Long getId() {
    return id;
  }

  public int getNilai() {
    return nilai;
  }

  public void setNilai(int nilai) {
    this.nilai = nilai;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
