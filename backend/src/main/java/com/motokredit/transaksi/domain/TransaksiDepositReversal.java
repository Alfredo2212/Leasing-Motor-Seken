package com.motokredit.transaksi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "transaksi_deposit_reversals")
public class TransaksiDepositReversal {

  public static final String STATUS_MENUNGGU_OTOR = "MENUNGGU_OTOR";
  public static final String STATUS_POSTED = "POSTED";
  public static final String STATUS_DITOLAK = "DITOLAK";
  public static final String STATUS_REVISI = "REVISI";
  public static final String STATUS_DIBATALKAN = "DIBATALKAN";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "deposit_id", nullable = false)
  private Long depositId;

  @Column(name = "loan_contract_id", nullable = false)
  private Long loanContractId;

  @Column(name = "user_pengaju_id", nullable = false)
  private Long userPengajuId;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal nominal;

  @Column(nullable = false, length = 1000)
  private String alasan;

  @Column(nullable = false, length = 16)
  private String status;

  @Column(name = "coa_debit_id")
  private Long coaDebitId;

  @Column(name = "coa_credit_id")
  private Long coaCreditId;

  @Column(name = "otorisasi_request_id")
  private Long otorisasiRequestId;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getId() {
    return id;
  }

  public Long getDepositId() {
    return depositId;
  }

  public void setDepositId(Long depositId) {
    this.depositId = depositId;
  }

  public Long getLoanContractId() {
    return loanContractId;
  }

  public void setLoanContractId(Long loanContractId) {
    this.loanContractId = loanContractId;
  }

  public Long getUserPengajuId() {
    return userPengajuId;
  }

  public void setUserPengajuId(Long userPengajuId) {
    this.userPengajuId = userPengajuId;
  }

  public BigDecimal getNominal() {
    return nominal;
  }

  public void setNominal(BigDecimal nominal) {
    this.nominal = nominal;
  }

  public String getAlasan() {
    return alasan;
  }

  public void setAlasan(String alasan) {
    this.alasan = alasan;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public Long getCoaDebitId() {
    return coaDebitId;
  }

  public void setCoaDebitId(Long coaDebitId) {
    this.coaDebitId = coaDebitId;
  }

  public Long getCoaCreditId() {
    return coaCreditId;
  }

  public void setCoaCreditId(Long coaCreditId) {
    this.coaCreditId = coaCreditId;
  }

  public Long getOtorisasiRequestId() {
    return otorisasiRequestId;
  }

  public void setOtorisasiRequestId(Long otorisasiRequestId) {
    this.otorisasiRequestId = otorisasiRequestId;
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
