package com.motokredit.master.kredit.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Jenis biaya kredit global + Pair 1/2 — Phase 6.2.2 (§12.15). */
@Entity
@Table(name = "master_kredit_jenis_biaya")
public class MasterKreditJenisBiaya {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 128)
  private String nama;

  @Column(name = "pair1_coa_debit_id")
  private Long pair1CoaDebitId;

  @Column(name = "pair1_coa_credit_id")
  private Long pair1CoaCreditId;

  @Column(name = "pair2_coa_debit_id")
  private Long pair2CoaDebitId;

  @Column(name = "pair2_coa_credit_id")
  private Long pair2CoaCreditId;

  @Column(name = "used_flag", nullable = false)
  private boolean usedFlag = false;

  @Column(name = "is_aktif", nullable = false)
  private boolean aktif = true;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getId() {
    return id;
  }

  public String getNama() {
    return nama;
  }

  public void setNama(String nama) {
    this.nama = nama;
  }

  public Long getPair1CoaDebitId() {
    return pair1CoaDebitId;
  }

  public void setPair1CoaDebitId(Long pair1CoaDebitId) {
    this.pair1CoaDebitId = pair1CoaDebitId;
  }

  public Long getPair1CoaCreditId() {
    return pair1CoaCreditId;
  }

  public void setPair1CoaCreditId(Long pair1CoaCreditId) {
    this.pair1CoaCreditId = pair1CoaCreditId;
  }

  public Long getPair2CoaDebitId() {
    return pair2CoaDebitId;
  }

  public void setPair2CoaDebitId(Long pair2CoaDebitId) {
    this.pair2CoaDebitId = pair2CoaDebitId;
  }

  public Long getPair2CoaCreditId() {
    return pair2CoaCreditId;
  }

  public void setPair2CoaCreditId(Long pair2CoaCreditId) {
    this.pair2CoaCreditId = pair2CoaCreditId;
  }

  public boolean isUsedFlag() {
    return usedFlag;
  }

  public void setUsedFlag(boolean usedFlag) {
    this.usedFlag = usedFlag;
  }

  public boolean isAktif() {
    return aktif;
  }

  public void setAktif(boolean aktif) {
    this.aktif = aktif;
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

  public boolean isPair1Complete() {
    return pair1CoaDebitId != null && pair1CoaCreditId != null;
  }

  public boolean isPair2Complete() {
    return pair2CoaDebitId != null && pair2CoaCreditId != null;
  }
}
