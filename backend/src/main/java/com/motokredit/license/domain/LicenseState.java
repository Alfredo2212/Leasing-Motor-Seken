package com.motokredit.license.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "license_state")
public class LicenseState {

  public static final short SINGLETON_ID = 1;

  @Id
  private Short id = SINGLETON_ID;

  @Column(name = "first_login_at")
  private Instant firstLoginAt;

  @Column(name = "first_login_business_date")
  private LocalDate firstLoginBusinessDate;

  @Column(name = "unlocked_at")
  private Instant unlockedAt;

  @Column(name = "redeemed_nonce", length = 256)
  private String redeemedNonce;

  @Column(name = "bound_machine_code", length = 25)
  private String boundMachineCode;

  @Column(name = "successful_eod_count", nullable = false)
  private int successfulEodCount;

  @Column(name = "edge_unlocked_at")
  private Instant edgeUnlockedAt;

  @Column(name = "edge_redeemed_nonce", length = 256)
  private String edgeRedeemedNonce;

  public Short getId() {
    return id;
  }

  public Instant getFirstLoginAt() {
    return firstLoginAt;
  }

  public void setFirstLoginAt(Instant firstLoginAt) {
    this.firstLoginAt = firstLoginAt;
  }

  public LocalDate getFirstLoginBusinessDate() {
    return firstLoginBusinessDate;
  }

  public void setFirstLoginBusinessDate(LocalDate firstLoginBusinessDate) {
    this.firstLoginBusinessDate = firstLoginBusinessDate;
  }

  public Instant getUnlockedAt() {
    return unlockedAt;
  }

  public void setUnlockedAt(Instant unlockedAt) {
    this.unlockedAt = unlockedAt;
  }

  public String getRedeemedNonce() {
    return redeemedNonce;
  }

  public void setRedeemedNonce(String redeemedNonce) {
    this.redeemedNonce = redeemedNonce;
  }

  public String getBoundMachineCode() {
    return boundMachineCode;
  }

  public void setBoundMachineCode(String boundMachineCode) {
    this.boundMachineCode = boundMachineCode;
  }

  public int getSuccessfulEodCount() {
    return successfulEodCount;
  }

  public void setSuccessfulEodCount(int successfulEodCount) {
    this.successfulEodCount = successfulEodCount;
  }

  public Instant getEdgeUnlockedAt() {
    return edgeUnlockedAt;
  }

  public void setEdgeUnlockedAt(Instant edgeUnlockedAt) {
    this.edgeUnlockedAt = edgeUnlockedAt;
  }

  public String getEdgeRedeemedNonce() {
    return edgeRedeemedNonce;
  }

  public void setEdgeRedeemedNonce(String edgeRedeemedNonce) {
    this.edgeRedeemedNonce = edgeRedeemedNonce;
  }
}
