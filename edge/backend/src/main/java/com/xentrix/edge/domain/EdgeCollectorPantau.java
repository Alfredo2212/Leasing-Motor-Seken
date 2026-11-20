package com.xentrix.edge.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "edge_collector_pantau")
public class EdgeCollectorPantau {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 16)
  private String mode;

  @Column(nullable = false, length = 16)
  private String cif;

  @Column(nullable = false, length = 255)
  private String nama;

  @Column(nullable = false, length = 32)
  private String norek;

  @Column(name = "hari_tunggak", nullable = false)
  private int hariTunggak;

  @Column(name = "saldo_titipan", nullable = false, precision = 18, scale = 2)
  private BigDecimal saldoTitipan = BigDecimal.ZERO;

  public Long getId() {
    return id;
  }

  public String getMode() {
    return mode;
  }

  public void setMode(String mode) {
    this.mode = mode;
  }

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

  public String getNorek() {
    return norek;
  }

  public void setNorek(String norek) {
    this.norek = norek;
  }

  public int getHariTunggak() {
    return hariTunggak;
  }

  public void setHariTunggak(int hariTunggak) {
    this.hariTunggak = hariTunggak;
  }

  public BigDecimal getSaldoTitipan() {
    return saldoTitipan;
  }

  public void setSaldoTitipan(BigDecimal saldoTitipan) {
    this.saldoTitipan = saldoTitipan;
  }
}
