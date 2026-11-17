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

/** Snapshot baki + KOL kontrak ACTIVE setelah langkah EOD (1)–(5), sebelum D+1. */
@Entity
@Table(name = "contract_eod_snapshots")
public class ContractEodSnapshot {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "eod_run_id", nullable = false)
  private Long eodRunId;

  @Column(name = "business_date", nullable = false)
  private LocalDate businessDate;

  @Column(name = "loan_contract_id", nullable = false)
  private Long loanContractId;

  @Column(name = "baki_debet", nullable = false, precision = 18, scale = 2)
  private BigDecimal bakiDebet;

  @Column(name = "kol_saat_itu")
  private Short kolSaatItu;

  /** KOL CIF pada saat snapshot EOD (denormalisasi dari loan_contracts.kol_cif). */
  @Column(name = "kol_cif_saat_itu")
  private Short kolCifSaatItu;

  /** NULL pada snapshot lama, sebelum kolom ini ada. Tulisan baru memakai 0 bila sumber null. */
  @Column(name = "saldo_titipan", precision = 18, scale = 2)
  private BigDecimal saldoTitipan;

  /** NULL pada snapshot lama, sebelum kolom ini ada. Tulisan baru memakai 0 bila sumber null. */
  @Column(name = "saldo_ppka", precision = 18, scale = 2)
  private BigDecimal saldoPpka;

  /**
   * False = agunan tidak disalin pada EOD itu (snapshot lama). True = penyalinan sudah dijalankan,
   * termasuk bila tidak ada agunan COMPLETE.
   */
  @Column(name = "agunan_disalin", nullable = false)
  private boolean agunanDisalin;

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

  public BigDecimal getBakiDebet() {
    return bakiDebet;
  }

  public void setBakiDebet(BigDecimal bakiDebet) {
    this.bakiDebet = bakiDebet;
  }

  public Short getKolSaatItu() {
    return kolSaatItu;
  }

  public void setKolSaatItu(Short kolSaatItu) {
    this.kolSaatItu = kolSaatItu;
  }

  public Short getKolCifSaatItu() {
    return kolCifSaatItu;
  }

  public void setKolCifSaatItu(Short kolCifSaatItu) {
    this.kolCifSaatItu = kolCifSaatItu;
  }

  public BigDecimal getSaldoTitipan() {
    return saldoTitipan;
  }

  public void setSaldoTitipan(BigDecimal saldoTitipan) {
    this.saldoTitipan = saldoTitipan;
  }

  public BigDecimal getSaldoPpka() {
    return saldoPpka;
  }

  public void setSaldoPpka(BigDecimal saldoPpka) {
    this.saldoPpka = saldoPpka;
  }

  public boolean isAgunanDisalin() {
    return agunanDisalin;
  }

  public void setAgunanDisalin(boolean agunanDisalin) {
    this.agunanDisalin = agunanDisalin;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
