package com.motokredit.denah.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "denah_lokasi_titik")
public class DenahLokasiTitik {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "debitur_id", nullable = false)
  private Long debiturId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 24)
  private DenahJenis jenis;

  @Column(length = 160)
  private String label;

  @Column(name = "alamat_teks")
  private String alamatTeks;

  private Double lat;

  private Double lng;

  @Column(nullable = false)
  private boolean aktif = true;

  @Column(name = "foto_path", length = 512)
  private String fotoPath;

  @Column(name = "map_path", length = 512)
  private String mapPath;

  @Column(name = "map_generated_at")
  private Instant mapGeneratedAt;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  public Long getId() {
    return id;
  }

  public void setId(Long id) {
    this.id = id;
  }

  public Long getDebiturId() {
    return debiturId;
  }

  public void setDebiturId(Long debiturId) {
    this.debiturId = debiturId;
  }

  public DenahJenis getJenis() {
    return jenis;
  }

  public void setJenis(DenahJenis jenis) {
    this.jenis = jenis;
  }

  public String getLabel() {
    return label;
  }

  public void setLabel(String label) {
    this.label = label;
  }

  public String getAlamatTeks() {
    return alamatTeks;
  }

  public void setAlamatTeks(String alamatTeks) {
    this.alamatTeks = alamatTeks;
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

  public boolean isAktif() {
    return aktif;
  }

  public void setAktif(boolean aktif) {
    this.aktif = aktif;
  }

  public String getFotoPath() {
    return fotoPath;
  }

  public void setFotoPath(String fotoPath) {
    this.fotoPath = fotoPath;
  }

  public String getMapPath() {
    return mapPath;
  }

  public void setMapPath(String mapPath) {
    this.mapPath = mapPath;
  }

  public Instant getMapGeneratedAt() {
    return mapGeneratedAt;
  }

  public void setMapGeneratedAt(Instant mapGeneratedAt) {
    this.mapGeneratedAt = mapGeneratedAt;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public boolean punyaMap() {
    return mapPath != null && !mapPath.isBlank();
  }
}
