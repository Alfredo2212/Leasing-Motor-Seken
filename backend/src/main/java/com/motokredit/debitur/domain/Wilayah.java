package com.motokredit.debitur.domain;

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
@Table(name = "wilayah")
public class Wilayah {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 16)
  private String kode;

  @Column(nullable = false, length = 128)
  private String nama;

  @Column(nullable = false)
  private short level;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "parent_id")
  private Wilayah parent;

  @Column(name = "kode_pos", length = 10)
  private String kodePos;

  @Column(nullable = false)
  private boolean aktif = true;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  public Long getId() {
    return id;
  }

  public String getKode() {
    return kode;
  }

  public String getNama() {
    return nama;
  }

  public short getLevel() {
    return level;
  }

  public Wilayah getParent() {
    return parent;
  }

  public String getKodePos() {
    return kodePos;
  }

  public boolean isAktif() {
    return aktif;
  }
}
