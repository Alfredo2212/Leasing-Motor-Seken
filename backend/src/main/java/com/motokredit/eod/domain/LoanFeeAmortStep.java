package com.motokredit.eod.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Audit step amortisasi Pair 2 — Section 4B.3. Jurnal COA = Phase 6. */
@Entity
@Table(name = "loan_fee_amort_steps")
public class LoanFeeAmortStep {

  public static final String JENIS_JTO_STEP = "JTO_STEP";
  public static final String JENIS_PENUTUP_STOP_AMOR = "PENUTUP_STOP_AMOR";
  public static final String JENIS_PENUTUP_PELUNASAN = "PENUTUP_PELUNASAN";
  public static final String JENIS_PENUTUP_EOD_CLOSEOUT = "PENUTUP_EOD_CLOSEOUT";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** Null jika penutup dari pelunasan (bukan EOD). */
  @Column(name = "eod_run_id")
  private Long eodRunId;

  @Column(name = "business_date", nullable = false)
  private LocalDate businessDate;

  @Column(name = "loan_contract_id", nullable = false)
  private Long loanContractId;

  @Column(name = "loan_fee_amort_state_id", nullable = false)
  private Long loanFeeAmortStateId;

  @Column(name = "loan_contract_biaya_id", nullable = false)
  private Long loanContractBiayaId;

  @Column(name = "no_angsuran")
  private Integer noAngsuran;

  @Column(name = "step_nominal", nullable = false, precision = 18, scale = 2)
  private BigDecimal stepNominal;

  @Column(name = "sisa_sebelum", nullable = false, precision = 18, scale = 2)
  private BigDecimal sisaSebelum;

  @Column(name = "sisa_sesudah", nullable = false, precision = 18, scale = 2)
  private BigDecimal sisaSesudah;

  @Column(nullable = false, length = 32)
  private String jenis;

  /** Diisi hanya untuk penutup pelunasan dipercepat — membedakan Pair 2 payoff dari EOD. */
  @Column(name = "early_payoff_id")
  private Long earlyPayoffId;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  public Long getId() {
    return id;
  }

  public Long getEodRunId() {
    return eodRunId;
  }

  public void setEodRunId(Long eodRunId) {
    this.eodRunId = eodRunId;
  }

  public LocalDate getBusinessDate() {
    return businessDate;
  }

  public void setBusinessDate(LocalDate businessDate) {
    this.businessDate = businessDate;
  }

  public Long getLoanContractId() {
    return loanContractId;
  }

  public void setLoanContractId(Long loanContractId) {
    this.loanContractId = loanContractId;
  }

  public Long getLoanFeeAmortStateId() {
    return loanFeeAmortStateId;
  }

  public void setLoanFeeAmortStateId(Long loanFeeAmortStateId) {
    this.loanFeeAmortStateId = loanFeeAmortStateId;
  }

  public Long getLoanContractBiayaId() {
    return loanContractBiayaId;
  }

  public void setLoanContractBiayaId(Long loanContractBiayaId) {
    this.loanContractBiayaId = loanContractBiayaId;
  }

  public Integer getNoAngsuran() {
    return noAngsuran;
  }

  public void setNoAngsuran(Integer noAngsuran) {
    this.noAngsuran = noAngsuran;
  }

  public BigDecimal getStepNominal() {
    return stepNominal;
  }

  public void setStepNominal(BigDecimal stepNominal) {
    this.stepNominal = stepNominal;
  }

  public BigDecimal getSisaSebelum() {
    return sisaSebelum;
  }

  public void setSisaSebelum(BigDecimal sisaSebelum) {
    this.sisaSebelum = sisaSebelum;
  }

  public BigDecimal getSisaSesudah() {
    return sisaSesudah;
  }

  public void setSisaSesudah(BigDecimal sisaSesudah) {
    this.sisaSesudah = sisaSesudah;
  }

  public String getJenis() {
    return jenis;
  }

  public void setJenis(String jenis) {
    this.jenis = jenis;
  }

  public Long getEarlyPayoffId() {
    return earlyPayoffId;
  }

  public void setEarlyPayoffId(Long earlyPayoffId) {
    this.earlyPayoffId = earlyPayoffId;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
