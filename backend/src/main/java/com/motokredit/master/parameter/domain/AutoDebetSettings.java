package com.motokredit.master.parameter.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "auto_debet_settings")
public class AutoDebetSettings {

  @Id
  private Short id = 1;

  @Column(name = "thresh_denda_pct", nullable = false, precision = 8, scale = 4)
  private BigDecimal threshDendaPct;

  @Column(name = "mode_denda", nullable = false, length = 64)
  private String modeDenda;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Short getId() {
    return id;
  }

  public BigDecimal getThreshDendaPct() {
    return threshDendaPct;
  }

  public void setThreshDendaPct(BigDecimal threshDendaPct) {
    this.threshDendaPct = threshDendaPct;
  }

  public String getModeDenda() {
    return modeDenda;
  }

  public void setModeDenda(String modeDenda) {
    this.modeDenda = modeDenda;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
