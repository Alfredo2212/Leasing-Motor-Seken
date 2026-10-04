package com.motokredit.pembukuan.rincianaba.domain;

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
@Table(name = "rincian_aba_deposito_perpanjangan")
public class RincianAbaDepositoPerpanjangan {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "rincian_aba_id", nullable = false)
  private Long rincianAbaId;

  @Column(nullable = false)
  private Integer urutan;

  @Column(name = "tanggal_jto_awal", nullable = false)
  private LocalDate tanggalJtoAwal;

  @Column(name = "tanggal_jto_baru", nullable = false)
  private LocalDate tanggalJtoBaru;

  @Column(name = "bunga_pa", nullable = false, precision = 8, scale = 4)
  private BigDecimal bungaPa;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "created_by")
  private Long createdBy;

  public Long getId() {
    return id;
  }

  public Long getRincianAbaId() {
    return rincianAbaId;
  }

  public void setRincianAbaId(Long rincianAbaId) {
    this.rincianAbaId = rincianAbaId;
  }

  public Integer getUrutan() {
    return urutan;
  }

  public void setUrutan(Integer urutan) {
    this.urutan = urutan;
  }

  public LocalDate getTanggalJtoAwal() {
    return tanggalJtoAwal;
  }

  public void setTanggalJtoAwal(LocalDate tanggalJtoAwal) {
    this.tanggalJtoAwal = tanggalJtoAwal;
  }

  public LocalDate getTanggalJtoBaru() {
    return tanggalJtoBaru;
  }

  public void setTanggalJtoBaru(LocalDate tanggalJtoBaru) {
    this.tanggalJtoBaru = tanggalJtoBaru;
  }

  public BigDecimal getBungaPa() {
    return bungaPa;
  }

  public void setBungaPa(BigDecimal bungaPa) {
    this.bungaPa = bungaPa;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Long getCreatedBy() {
    return createdBy;
  }

  public void setCreatedBy(Long createdBy) {
    this.createdBy = createdBy;
  }
}
