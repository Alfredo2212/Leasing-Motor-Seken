package com.motokredit.kehadiran.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalTime;

@Entity
@Table(name = "kehadiran_points")
public class KehadiranPoint {

  @Id
  @Column(name = "kode_cabang", length = 8)
  private String kodeCabang;

  @Column(name = "jam_masuk", nullable = false)
  private LocalTime jamMasuk = LocalTime.of(8, 0);

  @Column(name = "jam_pulang", nullable = false)
  private LocalTime jamPulang = LocalTime.of(17, 0);

  @Column
  private Double lat;

  @Column
  private Double lng;

  @Column(name = "radius_m", nullable = false)
  private int radiusM = 100;

  @Column(nullable = false)
  private boolean aktif = true;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  protected KehadiranPoint() {}

  public KehadiranPoint(String kodeCabang) {
    this.kodeCabang = kodeCabang;
  }

  @PrePersist
  @PreUpdate
  void touch() {
    updatedAt = Instant.now();
  }

  public boolean hasCoordinates() {
    return lat != null && lng != null;
  }

  public String getKodeCabang() {
    return kodeCabang;
  }

  public void setKodeCabang(String kodeCabang) {
    this.kodeCabang = kodeCabang;
  }

  public LocalTime getJamMasuk() {
    return jamMasuk;
  }

  public void setJamMasuk(LocalTime jamMasuk) {
    this.jamMasuk = jamMasuk;
  }

  public LocalTime getJamPulang() {
    return jamPulang;
  }

  public void setJamPulang(LocalTime jamPulang) {
    this.jamPulang = jamPulang;
  }

  public Double getLat() {
    return lat;
  }

  public void setLat(Double lat) {
    this.lat = lat;
  }

  public Double getLng() {
    return lng;
  }

  public void setLng(Double lng) {
    this.lng = lng;
  }

  public int getRadiusM() {
    return radiusM;
  }

  public void setRadiusM(int radiusM) {
    this.radiusM = radiusM;
  }

  public boolean isAktif() {
    return aktif;
  }

  public void setAktif(boolean aktif) {
    this.aktif = aktif;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }
}
