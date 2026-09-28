package com.motokredit.master.parameter.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "kolektibilitas")
public class Kolektibilitas {

  @Id
  private Short kol;

  @Column(name = "hari_min", nullable = false)
  private Integer hariMin;

  @Column(name = "hari_max")
  private Integer hariMax;

  @Column(name = "ppka_pct", precision = 8, scale = 4)
  private BigDecimal ppkaPct;

  @Column(name = "urutan_pemotongan", nullable = false, length = 16)
  private String urutanPemotongan;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Short getKol() {
    return kol;
  }

  public void setKol(Short kol) {
    this.kol = kol;
  }

  public Integer getHariMin() {
    return hariMin;
  }

  public void setHariMin(Integer hariMin) {
    this.hariMin = hariMin;
  }

  public Integer getHariMax() {
    return hariMax;
  }

  public void setHariMax(Integer hariMax) {
    this.hariMax = hariMax;
  }

  public BigDecimal getPpkaPct() {
    return ppkaPct;
  }

  public void setPpkaPct(BigDecimal ppkaPct) {
    this.ppkaPct = ppkaPct;
  }

  public String getUrutanPemotongan() {
    return urutanPemotongan;
  }

  public void setUrutanPemotongan(String urutanPemotongan) {
    this.urutanPemotongan = urutanPemotongan;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
