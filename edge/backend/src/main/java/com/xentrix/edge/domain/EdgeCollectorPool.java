package com.xentrix.edge.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "edge_collector_pool")
public class EdgeCollectorPool {

  @Id
  @Column(length = 16)
  private String cif;

  @Column(name = "debitur_id", nullable = false)
  private long debiturId;

  @Column(nullable = false, length = 255)
  private String nama;

  @Column(name = "norek_aktif", nullable = false, columnDefinition = "TEXT")
  private String norekAktif;

  @Column(name = "norek_pool_json", columnDefinition = "TEXT")
  private String norekPoolJson;

  @Column(name = "pushed_at", nullable = false)
  private Instant pushedAt = Instant.now();

  public String getCif() {
    return cif;
  }

  public void setCif(String cif) {
    this.cif = cif;
  }

  public long getDebiturId() {
    return debiturId;
  }

  public void setDebiturId(long debiturId) {
    this.debiturId = debiturId;
  }

  public String getNama() {
    return nama;
  }

  public void setNama(String nama) {
    this.nama = nama;
  }

  public String getNorekAktif() {
    return norekAktif;
  }

  public void setNorekAktif(String norekAktif) {
    this.norekAktif = norekAktif;
  }

  public String getNorekPoolJson() {
    return norekPoolJson;
  }

  public void setNorekPoolJson(String norekPoolJson) {
    this.norekPoolJson = norekPoolJson;
  }

  public void setPushedAt(Instant pushedAt) {
    this.pushedAt = pushedAt;
  }
}
