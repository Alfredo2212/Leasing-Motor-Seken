package com.xentrix.edge.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "edge_collector_angsuran")
public class EdgeCollectorAngsuran {

  @Id
  @Column(length = 16)
  private String cif;

  @Column(nullable = false, length = 255)
  private String nama;

  @Column(name = "no_hp", length = 32)
  private String noHp;

  @Column(columnDefinition = "TEXT")
  private String alamat;

  @Column(name = "as_of", length = 16)
  private String asOf;

  @Column(nullable = false, columnDefinition = "TEXT")
  private String payload;

  @Column(name = "pushed_at", nullable = false)
  private Instant pushedAt = Instant.now();

  public String getCif() {
    return cif;
  }

  public void setCif(String cif) {
    this.cif = cif;
  }

  public String getNama() {
    return nama;
  }

  public void setNama(String nama) {
    this.nama = nama;
  }

  public String getNoHp() {
    return noHp;
  }

  public void setNoHp(String noHp) {
    this.noHp = noHp;
  }

  public String getAlamat() {
    return alamat;
  }

  public void setAlamat(String alamat) {
    this.alamat = alamat;
  }

  public String getAsOf() {
    return asOf;
  }

  public void setAsOf(String asOf) {
    this.asOf = asOf;
  }

  public String getPayload() {
    return payload;
  }

  public void setPayload(String payload) {
    this.payload = payload;
  }

  public void setPushedAt(Instant pushedAt) {
    this.pushedAt = pushedAt;
  }
}
