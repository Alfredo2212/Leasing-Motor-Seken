package com.motokredit.otorisasi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "otorisasi_email_settings")
public class OtorisasiEmailSettings {

  public static final short SINGLETON_ID = 1;

  @Id
  private Short id = SINGLETON_ID;

  @Column(name = "master_on", nullable = false)
  private boolean masterOn;

  @Column(name = "request_core", nullable = false)
  private boolean requestCore;

  @Column(name = "request_edge", nullable = false)
  private boolean requestEdge;

  @Column(name = "status_core", nullable = false)
  private boolean statusCore;

  @Column(name = "status_edge", nullable = false)
  private boolean statusEdge;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Short getId() {
    return id;
  }

  public boolean isMasterOn() {
    return masterOn;
  }

  public void setMasterOn(boolean masterOn) {
    this.masterOn = masterOn;
  }

  public boolean isRequestCore() {
    return requestCore;
  }

  public void setRequestCore(boolean requestCore) {
    this.requestCore = requestCore;
  }

  public boolean isRequestEdge() {
    return requestEdge;
  }

  public void setRequestEdge(boolean requestEdge) {
    this.requestEdge = requestEdge;
  }

  public boolean isStatusCore() {
    return statusCore;
  }

  public void setStatusCore(boolean statusCore) {
    this.statusCore = statusCore;
  }

  public boolean isStatusEdge() {
    return statusEdge;
  }

  public void setStatusEdge(boolean statusEdge) {
    this.statusEdge = statusEdge;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
