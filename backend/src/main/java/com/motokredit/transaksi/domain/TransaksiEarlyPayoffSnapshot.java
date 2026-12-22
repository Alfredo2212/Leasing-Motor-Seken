package com.motokredit.transaksi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/** Snapshot state kontrak sebelum pelunasan POSTED — sumber kebenaran reverse Phase R4. */
@Entity
@Table(name = "transaksi_early_payoff_snapshots")
public class TransaksiEarlyPayoffSnapshot {

  @Id
  @Column(name = "early_payoff_id")
  private Long earlyPayoffId;

  @Column(name = "loan_contract_id", nullable = false)
  private Long loanContractId;

  @Column(name = "saldo_titipan", nullable = false, precision = 18, scale = 2)
  private BigDecimal saldoTitipan;

  @Column(name = "saldo_berjalan", nullable = false, precision = 18, scale = 2)
  private BigDecimal saldoBerjalan;

  @Column(name = "saldo_ppka_tercatat", nullable = false, precision = 18, scale = 2)
  private BigDecimal saldoPpkaTercatat;

  @Column(name = "status_kontrak", nullable = false, length = 40)
  private String statusKontrak;

  @Column(name = "kol_saat_ini")
  private Short kolSaatIni;

  @Column(name = "kol_cif")
  private Short kolCif;

  @Column(name = "jadwal_json", nullable = false, columnDefinition = "TEXT")
  private String jadwalJson;

  @Column(name = "amort_json", nullable = false, columnDefinition = "TEXT")
  private String amortJson;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  public Long getEarlyPayoffId() {
    return earlyPayoffId;
  }

  public void setEarlyPayoffId(Long earlyPayoffId) {
    this.earlyPayoffId = earlyPayoffId;
  }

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

  public BigDecimal getSaldoPpkaTercatat() {
    return saldoPpkaTercatat;
  }

  public void setSaldoPpkaTercatat(BigDecimal saldoPpkaTercatat) {
    this.saldoPpkaTercatat = saldoPpkaTercatat;
  }

  public String getStatusKontrak() {
    return statusKontrak;
  }

  public void setStatusKontrak(String statusKontrak) {
    this.statusKontrak = statusKontrak;
  }

  public Short getKolSaatIni() {
    return kolSaatIni;
  }

  public void setKolSaatIni(Short kolSaatIni) {
    this.kolSaatIni = kolSaatIni;
  }

  public Short getKolCif() {
    return kolCif;
  }

  public void setKolCif(Short kolCif) {
    this.kolCif = kolCif;
  }

  public String getJadwalJson() {
    return jadwalJson;
  }

  public void setJadwalJson(String jadwalJson) {
    this.jadwalJson = jadwalJson;
  }

  public String getAmortJson() {
    return amortJson;
  }

  public void setAmortJson(String amortJson) {
    this.amortJson = amortJson;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(Instant createdAt) {
    this.createdAt = createdAt;
  }
}
