package com.motokredit.eod.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "eod_runs")
public class EodRun {

  public static final String STATUS_SUCCESS = "SUCCESS";
  public static final String STATUS_FAILED = "FAILED";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "business_date", nullable = false)
  private LocalDate businessDate;

  @Column(nullable = false, length = 16)
  private String status;

  @Column(name = "started_at", nullable = false)
  private Instant startedAt = Instant.now();

  @Column(name = "finished_at")
  private Instant finishedAt;

  @Column(name = "triggered_by_user_id")
  private Long triggeredByUserId;

  @Column(name = "error_message", length = 512)
  private String errorMessage;

  @Column(name = "steps_summary")
  private String stepsSummary;

  public Long getId() {
    return id;
  }

  public LocalDate getBusinessDate() {
    return businessDate;
  }

  public void setBusinessDate(LocalDate businessDate) {
    this.businessDate = businessDate;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public Instant getStartedAt() {
    return startedAt;
  }

  public void setStartedAt(Instant startedAt) {
    this.startedAt = startedAt;
  }

  public Instant getFinishedAt() {
    return finishedAt;
  }

  public void setFinishedAt(Instant finishedAt) {
    this.finishedAt = finishedAt;
  }

  public Long getTriggeredByUserId() {
    return triggeredByUserId;
  }

  public void setTriggeredByUserId(Long triggeredByUserId) {
    this.triggeredByUserId = triggeredByUserId;
  }

  public String getErrorMessage() {
    return errorMessage;
  }

  public void setErrorMessage(String errorMessage) {
    this.errorMessage = errorMessage;
  }

  public String getStepsSummary() {
    return stepsSummary;
  }

  public void setStepsSummary(String stepsSummary) {
    this.stepsSummary = stepsSummary;
  }
}
