package com.motokredit.master.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/** Subset jenis biaya global yang dipilih per produk + nominal default. */
@Entity
@Table(name = "product_jenis_biaya")
public class ProductJenisBiaya {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "product_id", nullable = false)
  private Long productId;

  @Column(name = "jenis_biaya_id", nullable = false)
  private Long jenisBiayaId;

  @Column(name = "nominal_default", nullable = false, precision = 18, scale = 2)
  private BigDecimal nominalDefault = BigDecimal.ZERO;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getId() {
    return id;
  }

  public Long getProductId() {
    return productId;
  }

  public void setProductId(Long productId) {
    this.productId = productId;
  }

  public Long getJenisBiayaId() {
    return jenisBiayaId;
  }

  public void setJenisBiayaId(Long jenisBiayaId) {
    this.jenisBiayaId = jenisBiayaId;
  }

  public BigDecimal getNominalDefault() {
    return nominalDefault;
  }

  public void setNominalDefault(BigDecimal nominalDefault) {
    this.nominalDefault = nominalDefault;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
