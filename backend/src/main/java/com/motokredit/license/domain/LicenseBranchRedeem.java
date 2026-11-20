package com.motokredit.license.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "license_branch_redeems")
public class LicenseBranchRedeem {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private int seat;

  @Column(nullable = false, length = 256, unique = true)
  private String nonce;

  @Column(name = "kode_cabang", nullable = false, length = 3)
  private String kodeCabang;

  @Column(name = "redeemed_at", nullable = false)
  private Instant redeemedAt = Instant.now();

  protected LicenseBranchRedeem() {}

  public LicenseBranchRedeem(int seat, String nonce, String kodeCabang, Instant redeemedAt) {
    this.seat = seat;
    this.nonce = nonce;
    this.kodeCabang = kodeCabang;
    this.redeemedAt = redeemedAt;
  }

  public Long getId() {
    return id;
  }

  public int getSeat() {
    return seat;
  }

  public String getNonce() {
    return nonce;
  }

  public String getKodeCabang() {
    return kodeCabang;
  }

  public Instant getRedeemedAt() {
    return redeemedAt;
  }
}
