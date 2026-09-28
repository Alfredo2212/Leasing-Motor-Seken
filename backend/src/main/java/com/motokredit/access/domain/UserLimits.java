package com.motokredit.access.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "user_limits")
public class UserLimits {

  @Id
  @Column(name = "user_id")
  private Long userId;

  @Column(name = "limit_teller", precision = 18, scale = 2)
  private BigDecimal limitTeller;

  @Column(name = "limit_reversal", precision = 18, scale = 2)
  private BigDecimal limitReversal;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  protected UserLimits() {
  }

  public UserLimits(Long userId) {
    this.userId = userId;
  }

  public Long getUserId() {
    return userId;
  }

  public BigDecimal getLimitTeller() {
    return limitTeller;
  }

  public void setLimitTeller(BigDecimal limitTeller) {
    this.limitTeller = limitTeller;
  }

  public BigDecimal getLimitReversal() {
    return limitReversal;
  }

  public void setLimitReversal(BigDecimal limitReversal) {
    this.limitReversal = limitReversal;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
