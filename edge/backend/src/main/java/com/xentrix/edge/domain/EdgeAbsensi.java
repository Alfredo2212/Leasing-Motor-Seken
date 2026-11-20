package com.xentrix.edge.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
    name = "edge_absensi",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_edge_absensi_user_tanggal",
            columnNames = {"core_user_id", "tanggal"}))
public class EdgeAbsensi {

  public static final String SYNC_SUBMITTED = "SUBMITTED";
  public static final String SYNC_IMPORTED = "IMPORTED";
  public static final String SYNC_IMPORT_FAILED = "IMPORT_FAILED";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "core_user_id", nullable = false)
  private Long coreUserId;

  @Column(nullable = false)
  private LocalDate tanggal;

  @Column(name = "masuk_at")
  private Instant masukAt;

  @Column(name = "pulang_at")
  private Instant pulangAt;

  @Column(name = "kode_cabang_masuk", length = 8)
  private String kodeCabangMasuk;

  @Column(name = "kode_cabang_pulang", length = 8)
  private String kodeCabangPulang;

  @Column(name = "sync_status", nullable = false, length = 32)
  private String syncStatus = SYNC_SUBMITTED;

  @Column(name = "masuk_lat")
  private Double masukLat;

  @Column(name = "masuk_lng")
  private Double masukLng;

  @Column(name = "pulang_lat")
  private Double pulangLat;

  @Column(name = "pulang_lng")
  private Double pulangLng;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  protected EdgeAbsensi() {}

  public EdgeAbsensi(Long coreUserId, LocalDate tanggal) {
    this.coreUserId = coreUserId;
    this.tanggal = tanggal;
  }

  @PrePersist
  @PreUpdate
  void touch() {
    updatedAt = Instant.now();
  }

  public Long getId() {
    return id;
  }

  public Long getCoreUserId() {
    return coreUserId;
  }

  public LocalDate getTanggal() {
    return tanggal;
  }

  public Instant getMasukAt() {
    return masukAt;
  }

  public void setMasukAt(Instant masukAt) {
    this.masukAt = masukAt;
  }

  public Instant getPulangAt() {
    return pulangAt;
  }

  public void setPulangAt(Instant pulangAt) {
    this.pulangAt = pulangAt;
  }

  public String getKodeCabangMasuk() {
    return kodeCabangMasuk;
  }

  public void setKodeCabangMasuk(String kodeCabangMasuk) {
    this.kodeCabangMasuk = kodeCabangMasuk;
  }

  public String getKodeCabangPulang() {
    return kodeCabangPulang;
  }

  public void setKodeCabangPulang(String kodeCabangPulang) {
    this.kodeCabangPulang = kodeCabangPulang;
  }

  public String getSyncStatus() {
    return syncStatus;
  }

  public void setSyncStatus(String syncStatus) {
    this.syncStatus = syncStatus;
  }

  public Double getMasukLat() {
    return masukLat;
  }

  public void setMasukLat(Double masukLat) {
    this.masukLat = masukLat;
  }

  public Double getMasukLng() {
    return masukLng;
  }

  public void setMasukLng(Double masukLng) {
    this.masukLng = masukLng;
  }

  public Double getPulangLat() {
    return pulangLat;
  }

  public void setPulangLat(Double pulangLat) {
    this.pulangLat = pulangLat;
  }

  public Double getPulangLng() {
    return pulangLng;
  }

  public void setPulangLng(Double pulangLng) {
    this.pulangLng = pulangLng;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }
}
