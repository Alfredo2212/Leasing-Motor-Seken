package com.motokredit.accounting.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "journal_entries")
public class JournalEntry {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "business_date", nullable = false)
  private LocalDate businessDate;

  @Column(name = "event_type", nullable = false, length = 48)
  private String eventType;

  @Column(length = 255)
  private String keterangan;

  /** Keterangan input user (header jurnal); boleh null untuk jurnal lama. DB column remains keterangan_teller. */
  @Column(name = "keterangan_teller", length = 1000)
  private String keteranganUser;

  @Column(name = "source_type", length = 48)
  private String sourceType;

  @Column(name = "source_id")
  private Long sourceId;

  @Column(name = "loan_contract_id")
  private Long loanContractId;

  @Column(name = "eod_run_id")
  private Long eodRunId;

  /** User yang memposting jurnal (teller / sistem); boleh null untuk jurnal lama. */
  @Column(name = "created_by_user_id")
  private Long createdByUserId;

  /**
   * User yang mengotorisasi (otorisasi SETUJU). Null = tanpa otorisasi / jurnal sistem /
   * legacy.
   */
  @Column(name = "authorized_by_user_id")
  private Long authorizedByUserId;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  public Long getId() {
    return id;
  }

  public LocalDate getBusinessDate() {
    return businessDate;
  }

  public void setBusinessDate(LocalDate businessDate) {
    this.businessDate = businessDate;
  }

  public String getEventType() {
    return eventType;
  }

  public void setEventType(String eventType) {
    this.eventType = eventType;
  }

  public String getKeterangan() {
    return keterangan;
  }

  public void setKeterangan(String keterangan) {
    this.keterangan = keterangan;
  }

  public String getKeteranganUser() {
    return keteranganUser;
  }

  public void setKeteranganUser(String keteranganUser) {
    this.keteranganUser = keteranganUser;
  }

  public String getSourceType() {
    return sourceType;
  }

  public void setSourceType(String sourceType) {
    this.sourceType = sourceType;
  }

  public Long getSourceId() {
    return sourceId;
  }

  public void setSourceId(Long sourceId) {
    this.sourceId = sourceId;
  }

  public Long getLoanContractId() {
    return loanContractId;
  }

  public void setLoanContractId(Long loanContractId) {
    this.loanContractId = loanContractId;
  }

  public Long getEodRunId() {
    return eodRunId;
  }

  public void setEodRunId(Long eodRunId) {
    this.eodRunId = eodRunId;
  }

  public Long getCreatedByUserId() {
    return createdByUserId;
  }

  public void setCreatedByUserId(Long createdByUserId) {
    this.createdByUserId = createdByUserId;
  }

  public Long getAuthorizedByUserId() {
    return authorizedByUserId;
  }

  public void setAuthorizedByUserId(Long authorizedByUserId) {
    this.authorizedByUserId = authorizedByUserId;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
