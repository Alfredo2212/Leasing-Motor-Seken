package com.motokredit.loan.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "contract_balances")
public class ContractBalance {

  @Id
  @Column(name = "loan_contract_id")
  private Long loanContractId;

  @Column(name = "saldo_titipan", nullable = false, precision = 18, scale = 2)
  private BigDecimal saldoTitipan = BigDecimal.ZERO;

  @Column(name = "saldo_berjalan", nullable = false, precision = 18, scale = 2)
  private BigDecimal saldoBerjalan = BigDecimal.ZERO;

  @Column(name = "thresh_denda_pct", nullable = false, precision = 8, scale = 4)
  private BigDecimal threshDendaPct;

  @Column(name = "mode_denda", nullable = false, length = 64)
  private String modeDenda;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getLoanContractId() {
    return loanContractId;
  }

  public void setLoanContractId(Long loanContractId) {
    this.loanContractId = loanContractId;
  }

  public BigDecimal getSaldoTitipan() {
    return saldoTitipan;
  }

  public void setSaldoTitipan(BigDecimal saldoTitipan) {
    this.saldoTitipan = saldoTitipan;
  }

  public BigDecimal getSaldoBerjalan() {
    return saldoBerjalan;
  }

  public void setSaldoBerjalan(BigDecimal saldoBerjalan) {
    this.saldoBerjalan = saldoBerjalan;
  }

  public BigDecimal getThreshDendaPct() {
    return threshDendaPct;
  }

  public void setThreshDendaPct(BigDecimal threshDendaPct) {
    this.threshDendaPct = threshDendaPct;
  }

  public String getModeDenda() {
    return modeDenda;
  }

  public void setModeDenda(String modeDenda) {
    this.modeDenda = modeDenda;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
