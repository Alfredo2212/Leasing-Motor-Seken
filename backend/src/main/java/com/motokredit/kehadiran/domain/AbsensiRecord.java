package com.motokredit.kehadiran.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
    name = "absensi_records",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_absensi_records_user_tanggal",
            columnNames = {"core_user_id", "tanggal"}))
public class AbsensiRecord {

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

  @Column(name = "appeal_text", columnDefinition = "TEXT")
  private String appealText;

  @Column(name = "edge_updated_at")
  private Instant edgeUpdatedAt;

  @Column(name = "imported_at", nullable = false)
  private Instant importedAt = Instant.now();

  protected AbsensiRecord() {}

  public AbsensiRecord(Long coreUserId, LocalDate tanggal) {
    this.coreUserId = coreUserId;
    this.tanggal = tanggal;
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

  public String getAppealText() {
    return appealText;
  }

  public void setAppealText(String appealText) {
    this.appealText = appealText;
  }

  public Instant getEdgeUpdatedAt() {
    return edgeUpdatedAt;
  }

  public void setEdgeUpdatedAt(Instant edgeUpdatedAt) {
    this.edgeUpdatedAt = edgeUpdatedAt;
  }

  public Instant getImportedAt() {
    return importedAt;
  }

  public void setImportedAt(Instant importedAt) {
    this.importedAt = importedAt;
  }
}
