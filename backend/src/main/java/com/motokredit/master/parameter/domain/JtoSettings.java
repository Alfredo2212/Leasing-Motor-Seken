package com.motokredit.master.parameter.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "jto_settings")
public class JtoSettings {

  @Id
  private Short id = 1;

  @Column(name = "mode_jto", nullable = false, length = 64)
  private String modeJto;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Short getId() {
    return id;
  }

  public String getModeJto() {
    return modeJto;
  }

  public void setModeJto(String modeJto) {
    this.modeJto = modeJto;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
