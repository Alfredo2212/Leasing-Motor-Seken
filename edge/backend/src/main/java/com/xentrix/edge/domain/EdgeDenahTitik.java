package com.xentrix.edge.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "edge_denah_titik")
public class EdgeDenahTitik {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 64)
  private String ref;

  @Column(name = "debitur_id", nullable = false)
  private long debiturId;

  @Column(nullable = false, length = 16)
  private String cif;

  @Column(nullable = false, length = 160)
  private String label;

  @Column(nullable = false)
  private double lat;

  @Column(nullable = false)
  private double lng;

  @Column
  private byte[] foto;

  @Column(name = "pushed_at", nullable = false)
  private Instant pushedAt = Instant.now();

  public Long getId() {
    return id;
  }

  public String getRef() {
    return ref;
  }

  public void setRef(String ref) {
    this.ref = ref;
  }

  public long getDebiturId() {
    return debiturId;
  }

  public void setDebiturId(long debiturId) {
    this.debiturId = debiturId;
  }

  public String getCif() {
    return cif;
  }

  public void setCif(String cif) {
    this.cif = cif;
  }

  public String getLabel() {
    return label;
  }

  public void setLabel(String label) {
    this.label = label;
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

  public byte[] getFoto() {
    return foto;
  }

  public void setFoto(byte[] foto) {
    this.foto = foto;
  }

  public void setPushedAt(Instant pushedAt) {
    this.pushedAt = pushedAt;
  }
}
