package com.motokredit.master.parameter.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "pelunasan_dipercepat_settings")
public class PelunasanDipercepatSettings {

  @Id
  private Short id = 1;

  @Column(name = "mode_bunga", nullable = false, length = 64)
  private String modeBunga;

  @Column(name = "penalty_pct_default", nullable = false, precision = 8, scale = 4)
  private BigDecimal penaltyPctDefault;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Short getId() {
    return id;
  }

  public String getModeBunga() {
    return modeBunga;
  }

  public void setModeBunga(String modeBunga) {
    this.modeBunga = modeBunga;
  }

  public BigDecimal getPenaltyPctDefault() {
    return penaltyPctDefault;
  }

  public void setPenaltyPctDefault(BigDecimal penaltyPctDefault) {
    this.penaltyPctDefault = penaltyPctDefault;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
