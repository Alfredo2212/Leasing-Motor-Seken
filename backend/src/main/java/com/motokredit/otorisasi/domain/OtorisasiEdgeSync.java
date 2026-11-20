package com.motokredit.otorisasi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "otorisasi_edge_sync")
public class OtorisasiEdgeSync {

  public static final String NEED_PUSH = "NEED_PUSH";
  public static final String ON_EDGE = "ON_EDGE";
  public static final String NEED_REMOVE = "NEED_REMOVE";
  public static final String NEED_CONFIRM = "NEED_CONFIRM";
  public static final String DONE = "DONE";

  @Id
  @Column(name = "request_id")
  private Long requestId;

  @Column(nullable = false, length = 32)
  private String state = NEED_PUSH;

  @Column(name = "confirm_ok")
  private Boolean confirmOk;

  @Column(name = "confirm_message", length = 512)
  private String confirmMessage;

  @Column(name = "last_error", length = 512)
  private String lastError;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getRequestId() {
    return requestId;
  }

  public void setRequestId(Long requestId) {
    this.requestId = requestId;
  }

  public String getState() {
    return state;
  }

  public void setState(String state) {
    this.state = state;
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

  public String getLastError() {
    return lastError;
  }

  public void setLastError(String lastError) {
    this.lastError = lastError;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
