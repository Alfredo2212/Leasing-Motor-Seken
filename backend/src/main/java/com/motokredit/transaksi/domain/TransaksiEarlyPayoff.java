package com.motokredit.transaksi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "transaksi_early_payoffs")
public class TransaksiEarlyPayoff {

  public static final String STATUS_MENUNGGU_OTOR = "MENUNGGU_OTOR";
  public static final String STATUS_POSTED = "POSTED";
  public static final String STATUS_DITOLAK = "DITOLAK";
  public static final String STATUS_REVISI = "REVISI";
  public static final String STATUS_DIBATALKAN = "DIBATALKAN";
  public static final String STATUS_REVERSED = "REVERSED";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "loan_contract_id", nullable = false)
  private Long loanContractId;

  @Column(name = "nomor_rekening_kredit", nullable = false, length = 64)
  private String nomorRekeningKredit;

  @Column(name = "user_pengaju_id", nullable = false)
  private Long userPengajuId;

  @Column(name = "mode_bunga", nullable = false, length = 64)
  private String modeBunga;

  @Column(name = "penalty_pct", nullable = false, precision = 8, scale = 4)
  private BigDecimal penaltyPct;

  @Column(name = "pokok_component", nullable = false, precision = 18, scale = 2)
  private BigDecimal pokokComponent;

  @Column(name = "bunga_component", nullable = false, precision = 18, scale = 2)
  private BigDecimal bungaComponent;

  @Column(name = "dasar_penalty", nullable = false, precision = 18, scale = 2)
  private BigDecimal dasarPenalty;

  @Column(name = "penalty_amount", nullable = false, precision = 18, scale = 2)
  private BigDecimal penaltyAmount;

  @Column(name = "denda_component", nullable = false, precision = 18, scale = 2)
  private BigDecimal dendaComponent;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal total;

  @Column(name = "saldo_titipan_saat_aju", nullable = false, precision = 18, scale = 2)
  private BigDecimal saldoTitipanSaatAju;

  @Column(name = "tanggal_sistem", nullable = false)
  private LocalDate tanggalSistem;

  @Column(nullable = false, length = 16)
  private String status;

  @Column(name = "coa_debit_pokok_id")
  private Long coaDebitPokokId;

  @Column(name = "coa_credit_pokok_id")
  private Long coaCreditPokokId;

  @Column(name = "coa_debit_bunga_id")
  private Long coaDebitBungaId;

  @Column(name = "coa_credit_bunga_id")
  private Long coaCreditBungaId;

  @Column(name = "coa_debit_penalty_id")
  private Long coaDebitPenaltyId;

  @Column(name = "coa_credit_penalty_id")
  private Long coaCreditPenaltyId;

  @Column(name = "coa_debit_denda_id")
  private Long coaDebitDendaId;

  @Column(name = "coa_credit_denda_id")
  private Long coaCreditDendaId;

  @Column(name = "otorisasi_request_id")
  private Long otorisasiRequestId;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getId() {
    return id;
  }

  public Long getLoanContractId() {
    return loanContractId;
  }

  public void setLoanContractId(Long loanContractId) {
    this.loanContractId = loanContractId;
  }

  public String getNomorRekeningKredit() {
    return nomorRekeningKredit;
  }

  public void setNomorRekeningKredit(String nomorRekeningKredit) {
    this.nomorRekeningKredit = nomorRekeningKredit;
  }

  public Long getUserPengajuId() {
    return userPengajuId;
  }

  public void setUserPengajuId(Long userPengajuId) {
    this.userPengajuId = userPengajuId;
  }

  public String getModeBunga() {
    return modeBunga;
  }

  public void setModeBunga(String modeBunga) {
    this.modeBunga = modeBunga;
  }

  public BigDecimal getPenaltyPct() {
    return penaltyPct;
  }

  public void setPenaltyPct(BigDecimal penaltyPct) {
    this.penaltyPct = penaltyPct;
  }

  public BigDecimal getPokokComponent() {
    return pokokComponent;
  }

  public void setPokokComponent(BigDecimal pokokComponent) {
    this.pokokComponent = pokokComponent;
  }

  public BigDecimal getBungaComponent() {
    return bungaComponent;
  }

  public void setBungaComponent(BigDecimal bungaComponent) {
    this.bungaComponent = bungaComponent;
  }

  public BigDecimal getDasarPenalty() {
    return dasarPenalty;
  }

  public void setDasarPenalty(BigDecimal dasarPenalty) {
    this.dasarPenalty = dasarPenalty;
  }

  public BigDecimal getPenaltyAmount() {
    return penaltyAmount;
  }

  public void setPenaltyAmount(BigDecimal penaltyAmount) {
    this.penaltyAmount = penaltyAmount;
  }

  public BigDecimal getDendaComponent() {
    return dendaComponent;
  }

  public void setDendaComponent(BigDecimal dendaComponent) {
    this.dendaComponent = dendaComponent;
  }

  public BigDecimal getTotal() {
    return total;
  }

  public void setTotal(BigDecimal total) {
    this.total = total;
  }

  public BigDecimal getSaldoTitipanSaatAju() {
    return saldoTitipanSaatAju;
  }

  public void setSaldoTitipanSaatAju(BigDecimal saldoTitipanSaatAju) {
    this.saldoTitipanSaatAju = saldoTitipanSaatAju;
  }

  public LocalDate getTanggalSistem() {
    return tanggalSistem;
  }

  public void setTanggalSistem(LocalDate tanggalSistem) {
    this.tanggalSistem = tanggalSistem;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public Long getCoaDebitPokokId() {
    return coaDebitPokokId;
  }

  public void setCoaDebitPokokId(Long coaDebitPokokId) {
    this.coaDebitPokokId = coaDebitPokokId;
  }

  public Long getCoaCreditPokokId() {
    return coaCreditPokokId;
  }

  public void setCoaCreditPokokId(Long coaCreditPokokId) {
    this.coaCreditPokokId = coaCreditPokokId;
  }

  public Long getCoaDebitBungaId() {
    return coaDebitBungaId;
  }

  public void setCoaDebitBungaId(Long coaDebitBungaId) {
    this.coaDebitBungaId = coaDebitBungaId;
  }

  public Long getCoaCreditBungaId() {
    return coaCreditBungaId;
  }

  public void setCoaCreditBungaId(Long coaCreditBungaId) {
    this.coaCreditBungaId = coaCreditBungaId;
  }

  public Long getCoaDebitPenaltyId() {
    return coaDebitPenaltyId;
  }

  public void setCoaDebitPenaltyId(Long coaDebitPenaltyId) {
    this.coaDebitPenaltyId = coaDebitPenaltyId;
  }

  public Long getCoaCreditPenaltyId() {
    return coaCreditPenaltyId;
  }

  public void setCoaCreditPenaltyId(Long coaCreditPenaltyId) {
    this.coaCreditPenaltyId = coaCreditPenaltyId;
  }

  public Long getCoaDebitDendaId() {
    return coaDebitDendaId;
  }

  public void setCoaDebitDendaId(Long coaDebitDendaId) {
    this.coaDebitDendaId = coaDebitDendaId;
  }

  public Long getCoaCreditDendaId() {
    return coaCreditDendaId;
  }

  public void setCoaCreditDendaId(Long coaCreditDendaId) {
    this.coaCreditDendaId = coaCreditDendaId;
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
