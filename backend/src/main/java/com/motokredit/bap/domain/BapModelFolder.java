package com.motokredit.bap.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "bap_model_folder")
public class BapModelFolder {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 120)
  private String label;

  @Column(name = "ikut_cetak", nullable = false)
  private boolean ikutCetak = true;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  protected BapModelFolder() {}

  public BapModelFolder(String label) {
    this.label = label;
  }

  public Long getId() {
    return id;
  }

  public String getLabel() {
    return label;
  }

  public boolean isIkutCetak() {
    return ikutCetak;
  }

  public void setIkutCetak(boolean ikutCetak) {
    this.ikutCetak = ikutCetak;
  }
}
