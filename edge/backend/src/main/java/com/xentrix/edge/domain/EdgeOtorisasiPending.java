package com.xentrix.edge.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "edge_otorisasi_pending")
public class EdgeOtorisasiPending {

  public static final String STATUS_PENDING = "PENDING";
  public static final String STATUS_DECIDED = "DECIDED";
  public static final String STATUS_CONFIRMED = "CONFIRMED";

  @Id
  @Column(name = "core_request_id")
  private Long coreRequestId;

  @Column(name = "assignee_user_id", nullable = false)
  private long assigneeUserId;

  @Column(nullable = false, length = 64)
  private String jenis;

  @Column(name = "pengaju_nama", nullable = false, length = 160)
  private String pengajuNama;

  @Column(name = "assignee_nama", nullable = false, length = 160)
  private String assigneeNama;

  @Column(name = "loan_contract_id")
  private Long loanContractId;

  @Column(name = "no_referensi", length = 64)
  private String noReferensi;

  @Column(precision = 18, scale = 2)
  private BigDecimal plafon;

  @Column(name = "snapshot_ringkas", columnDefinition = "TEXT")
  private String snapshotRingkas;

  @Column(name = "created_at_core", nullable = false)
  private Instant createdAtCore;

  @Column(name = "local_status", nullable = false, length = 16)
  private String localStatus = STATUS_PENDING;

  @Column(name = "decided_aksi", length = 16)
  private String decidedAksi;

  @Column(name = "decided_keterangan", length = 1000)
  private String decidedKeterangan;

  @Column(name = "decided_at")
  private Instant decidedAt;

  @Column(name = "confirm_ok")
  private Boolean confirmOk;

  @Column(name = "confirm_message", length = 512)
  private String confirmMessage;

  @Column(name = "confirmed_at")
  private Instant confirmedAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getCoreRequestId() {
    return coreRequestId;
  }

  public void setCoreRequestId(Long coreRequestId) {
    this.coreRequestId = coreRequestId;
  }

  public long getAssigneeUserId() {
    return assigneeUserId;
  }

  public void setAssigneeUserId(long assigneeUserId) {
    this.assigneeUserId = assigneeUserId;
  }

  public String getJenis() {
    return jenis;
  }

  public void setJenis(String jenis) {
    this.jenis = jenis;
  }

  public String getPengajuNama() {
    return pengajuNama;
  }

  public void setPengajuNama(String pengajuNama) {
    this.pengajuNama = pengajuNama;
  }

  public String getAssigneeNama() {
    return assigneeNama;
  }

  public void setAssigneeNama(String assigneeNama) {
    this.assigneeNama = assigneeNama;
  }

  public Long getLoanContractId() {
    return loanContractId;
  }

  public void setLoanContractId(Long loanContractId) {
    this.loanContractId = loanContractId;
  }

  public String getNoReferensi() {
    return noReferensi;
  }

  public void setNoReferensi(String noReferensi) {
    this.noReferensi = noReferensi;
  }

  public BigDecimal getPlafon() {
    return plafon;
  }

  public void setPlafon(BigDecimal plafon) {
    this.plafon = plafon;
  }

  public String getSnapshotRingkas() {
    return snapshotRingkas;
  }

  public void setSnapshotRingkas(String snapshotRingkas) {
    this.snapshotRingkas = snapshotRingkas;
  }

  public Instant getCreatedAtCore() {
    return createdAtCore;
  }

  public void setCreatedAtCore(Instant createdAtCore) {
    this.createdAtCore = createdAtCore;
  }

  public String getLocalStatus() {
    return localStatus;
  }

  public void setLocalStatus(String localStatus) {
    this.localStatus = localStatus;
  }

  public String getDecidedAksi() {
    return decidedAksi;
  }

  public void setDecidedAksi(String decidedAksi) {
    this.decidedAksi = decidedAksi;
  }

  public String getDecidedKeterangan() {
    return decidedKeterangan;
  }

  public void setDecidedKeterangan(String decidedKeterangan) {
    this.decidedKeterangan = decidedKeterangan;
  }

  public Instant getDecidedAt() {
    return decidedAt;
  }

  public void setDecidedAt(Instant decidedAt) {
    this.decidedAt = decidedAt;
  }

  public Boolean getConfirmOk() {
    return confirmOk;
  }

  public void setConfirmOk(Boolean confirmOk) {
    this.confirmOk = confirmOk;
  }

  public String getConfirmMessage() {
    return confirmMessage;
  }

  public void setConfirmMessage(String confirmMessage) {
    this.confirmMessage = confirmMessage;
  }

  public Instant getConfirmedAt() {
    return confirmedAt;
  }

  public void setConfirmedAt(Instant confirmedAt) {
    this.confirmedAt = confirmedAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
