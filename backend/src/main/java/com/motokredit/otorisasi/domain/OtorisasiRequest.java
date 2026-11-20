package com.motokredit.otorisasi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "otorisasi_requests")
public class OtorisasiRequest {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 64)
  private String jenis;

  @Column(nullable = false, length = 32)
  private String status;

  @Column(nullable = false, length = 16)
  private String jalur;

  @Column(name = "loan_contract_id")
  private Long loanContractId;

  @Column(name = "debitur_id")
  private Long debiturId;

  @Column(name = "agunan_id")
  private Long agunanId;

  @Column(name = "persediaan_id")
  private Long persediaanId;

  @Column(name = "user_pengaju_id", nullable = false)
  private Long userPengajuId;

  @Column(name = "assignee_user_id", nullable = false)
  private Long assigneeUserId;

  @Column(length = 1000)
  private String keterangan;

  @Column(name = "snapshot_ringkas", columnDefinition = "TEXT")
  private String snapshotRingkas;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "decided_at")
  private Instant decidedAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  /** True jika putusan akhir diterapkan dari jalur Edge. */
  @Column(name = "via_edge", nullable = false)
  private boolean viaEdge;

  public Long getId() {
    return id;
  }

  public String getJenis() {
    return jenis;
  }

  public void setJenis(String jenis) {
    this.jenis = jenis;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public String getJalur() {
    return jalur;
  }

  public void setJalur(String jalur) {
    this.jalur = jalur;
  }

  public Long getLoanContractId() {
    return loanContractId;
  }

  public void setLoanContractId(Long loanContractId) {
    this.loanContractId = loanContractId;
  }

  public Long getDebiturId() {
    return debiturId;
  }

  public void setDebiturId(Long debiturId) {
    this.debiturId = debiturId;
  }

  public Long getAgunanId() {
    return agunanId;
  }

  public void setAgunanId(Long agunanId) {
    this.agunanId = agunanId;
  }

  public Long getPersediaanId() {
    return persediaanId;
  }

  public void setPersediaanId(Long persediaanId) {
    this.persediaanId = persediaanId;
  }

  public Long getUserPengajuId() {
    return userPengajuId;
  }

  public void setUserPengajuId(Long userPengajuId) {
    this.userPengajuId = userPengajuId;
  }

  public Long getAssigneeUserId() {
    return assigneeUserId;
  }

  public void setAssigneeUserId(Long assigneeUserId) {
    this.assigneeUserId = assigneeUserId;
  }

  public String getKeterangan() {
    return keterangan;
  }

  public void setKeterangan(String keterangan) {
    this.keterangan = keterangan;
  }

  public String getSnapshotRingkas() {
    return snapshotRingkas;
  }

  public void setSnapshotRingkas(String snapshotRingkas) {
    this.snapshotRingkas = snapshotRingkas;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getDecidedAt() {
    return decidedAt;
  }

  public void setDecidedAt(Instant decidedAt) {
    this.decidedAt = decidedAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }

  public boolean isViaEdge() {
    return viaEdge;
  }

  public void setViaEdge(boolean viaEdge) {
    this.viaEdge = viaEdge;
  }
}
