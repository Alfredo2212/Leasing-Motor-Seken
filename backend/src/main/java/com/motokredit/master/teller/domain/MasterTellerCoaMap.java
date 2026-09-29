package com.motokredit.master.teller.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "master_teller_coa_maps")
public class MasterTellerCoaMap {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "mapping_code", nullable = false, length = 32)
  private String mappingCode;

  @Column(name = "coa_debit_id")
  private Long coaDebitId;

  @Column(name = "coa_credit_id")
  private Long coaCreditId;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  @Column(name = "updated_by")
  private Long updatedBy;

  public Long getId() {
    return id;
  }

  public Long getUserId() {
    return userId;
  }

  public void setUserId(Long userId) {
    this.userId = userId;
  }

  public String getMappingCode() {
    return mappingCode;
  }

  public void setMappingCode(String mappingCode) {
    this.mappingCode = mappingCode;
  }

  public Long getCoaDebitId() {
    return coaDebitId;
  }

  public void setCoaDebitId(Long coaDebitId) {
    this.coaDebitId = coaDebitId;
  }

  public Long getCoaCreditId() {
    return coaCreditId;
  }

  public void setCoaCreditId(Long coaCreditId) {
    this.coaCreditId = coaCreditId;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public Long getUpdatedBy() {
    return updatedBy;
  }

  public void setUpdatedBy(Long updatedBy) {
    this.updatedBy = updatedBy;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }

  /** Kedua sisi terisi — dipakai gate setoran/penarikan yang wajib Dr+Cr. */
  public boolean isComplete() {
    return coaDebitId != null && coaCreditId != null;
  }

  /** Lengkap menurut aturan sisi wajib per {@code mappingCode}. */
  public boolean isLengkapForCode() {
    return MasterTellerMappingCodes.isLengkap(mappingCode, coaDebitId, coaCreditId);
  }
}
