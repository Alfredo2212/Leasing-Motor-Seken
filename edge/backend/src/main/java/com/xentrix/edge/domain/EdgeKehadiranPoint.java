package com.xentrix.edge.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalTime;

@Entity
@Table(name = "edge_kehadiran_points")
public class EdgeKehadiranPoint {

  @Id
  @Column(name = "kode_cabang", length = 8)
  private String kodeCabang;

  @Column(name = "jam_masuk", nullable = false)
  private LocalTime jamMasuk;

  @Column(name = "jam_pulang", nullable = false)
  private LocalTime jamPulang;

  @Column(nullable = false)
  private double lat;

  @Column(nullable = false)
  private double lng;

  @Column(name = "radius_m", nullable = false)
  private int radiusM;

  @Column(name = "core_updated_at")
  private Instant coreUpdatedAt;

  @Column(name = "pushed_at", nullable = false)
  private Instant pushedAt = Instant.now();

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

  public double getLat() {
    return lat;
  }

  public void setLat(double lat) {
    this.lat = lat;
  }

  public double getLng() {
    return lng;
  }

  public void setLng(double lng) {
    this.lng = lng;
  }

  public int getRadiusM() {
    return radiusM;
  }

  public void setRadiusM(int radiusM) {
    this.radiusM = radiusM;
  }

  public Instant getCoreUpdatedAt() {
    return coreUpdatedAt;
  }

  public void setCoreUpdatedAt(Instant coreUpdatedAt) {
    this.coreUpdatedAt = coreUpdatedAt;
  }

  public Instant getPushedAt() {
    return pushedAt;
  }

  public void setPushedAt(Instant pushedAt) {
    this.pushedAt = pushedAt;
  }
}
