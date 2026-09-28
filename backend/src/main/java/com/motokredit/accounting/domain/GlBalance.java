package com.motokredit.accounting.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "gl_balances")
public class GlBalance {

  @Id
  @Column(name = "coa_id")
  private Long coaId;

  @Column(name = "saldo_debet", nullable = false, precision = 18, scale = 2)
  private BigDecimal saldoDebet = BigDecimal.ZERO;

  @Column(name = "saldo_kredit", nullable = false, precision = 18, scale = 2)
  private BigDecimal saldoKredit = BigDecimal.ZERO;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getCoaId() {
    return coaId;
  }

  public void setCoaId(Long coaId) {
    this.coaId = coaId;
  }

  public BigDecimal getSaldoDebet() {
    return saldoDebet;
  }

  public void setSaldoDebet(BigDecimal saldoDebet) {
    this.saldoDebet = saldoDebet;
  }

  public BigDecimal getSaldoKredit() {
    return saldoKredit;
  }

  public void setSaldoKredit(BigDecimal saldoKredit) {
    this.saldoKredit = saldoKredit;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
