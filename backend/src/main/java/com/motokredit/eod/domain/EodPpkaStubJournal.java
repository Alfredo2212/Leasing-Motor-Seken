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

/** Stub jurnal PPKA EOD (bukan GL) — Section 4B.5. Jurnal AUTO = Phase 6. */
@Entity
@Table(name = "eod_ppka_stub_journals")
public class EodPpkaStubJournal {

  public static final String JENIS_FORM = "PPKA_FORM";
  public static final String JENIS_ADJUST = "PPKA_ADJUST";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "eod_run_id")
  private Long eodRunId;

  @Column(name = "business_date", nullable = false)
  private LocalDate businessDate;

  @Column(name = "loan_contract_id", nullable = false)
  private Long loanContractId;

  @Column(name = "kol_saat_itu", nullable = false)
  private short kolSaatItu;

  @Column(name = "baki_debet", nullable = false, precision = 18, scale = 2)
  private BigDecimal bakiDebet;

  @Column(name = "ppka_pct", nullable = false, precision = 8, scale = 4)
  private BigDecimal ppkaPct;

  @Column(name = "sigma_taksasi", precision = 18, scale = 2)
  private BigDecimal sigmaTaksasi;

  @Column(name = "target_ppka", nullable = false, precision = 18, scale = 2)
  private BigDecimal targetPpka;

  @Column(name = "saldo_sebelum", nullable = false, precision = 18, scale = 2)
  private BigDecimal saldoSebelum;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal delta;

  @Column(nullable = false, length = 32)
  private String jenis;

  @Column(name = "coa_debet_id")
  private Long coaDebetId;

  @Column(name = "coa_kredit_id")
  private Long coaKreditId;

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

  public short getKolSaatItu() {
    return kolSaatItu;
  }

  public void setKolSaatItu(short kolSaatItu) {
    this.kolSaatItu = kolSaatItu;
  }

  public BigDecimal getBakiDebet() {
    return bakiDebet;
  }

  public void setBakiDebet(BigDecimal bakiDebet) {
    this.bakiDebet = bakiDebet;
  }

  public BigDecimal getPpkaPct() {
    return ppkaPct;
  }

  public void setPpkaPct(BigDecimal ppkaPct) {
    this.ppkaPct = ppkaPct;
  }

  public BigDecimal getSigmaTaksasi() {
    return sigmaTaksasi;
  }

  public void setSigmaTaksasi(BigDecimal sigmaTaksasi) {
    this.sigmaTaksasi = sigmaTaksasi;
  }

  public BigDecimal getTargetPpka() {
    return targetPpka;
  }

  public void setTargetPpka(BigDecimal targetPpka) {
    this.targetPpka = targetPpka;
  }

  public BigDecimal getSaldoSebelum() {
    return saldoSebelum;
  }

  public void setSaldoSebelum(BigDecimal saldoSebelum) {
    this.saldoSebelum = saldoSebelum;
  }

  public BigDecimal getDelta() {
    return delta;
  }

  public void setDelta(BigDecimal delta) {
    this.delta = delta;
  }

  public String getJenis() {
    return jenis;
  }

  public void setJenis(String jenis) {
    this.jenis = jenis;
  }

  public Long getCoaDebetId() {
    return coaDebetId;
  }

  public void setCoaDebetId(Long coaDebetId) {
    this.coaDebetId = coaDebetId;
  }

  public Long getCoaKreditId() {
    return coaKreditId;
  }

  public void setCoaKreditId(Long coaKreditId) {
    this.coaKreditId = coaKreditId;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
