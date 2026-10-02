package com.motokredit.master.coa.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "coa_warna_settings")
@IdClass(CoaWarnaSettingsId.class)
public class CoaWarnaSettings {

  @Id
  @Column(name = "root_kode", nullable = false, length = 6)
  private String rootKode;

  @Id
  @Column(name = "level", nullable = false)
  private short level;

  @Column(name = "color_hex", nullable = false, length = 7)
  private String colorHex;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public String getRootKode() {
    return rootKode;
  }

  public void setRootKode(String rootKode) {
    this.rootKode = rootKode;
  }

  public short getLevel() {
    return level;
  }

  public void setLevel(short level) {
    this.level = level;
  }

  public String getColorHex() {
    return colorHex;
  }

  public void setColorHex(String colorHex) {
    this.colorHex = colorHex;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
