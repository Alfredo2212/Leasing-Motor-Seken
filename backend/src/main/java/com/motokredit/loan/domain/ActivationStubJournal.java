package com.motokredit.loan.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/** Stub jurnal aktivasi (bukan GL) — Pair 1 & PPKA awal sampai Module 6. */
@Entity
@Table(name = "activation_stub_journals")
public class ActivationStubJournal {

  public static final String JENIS_LOAN_DISBURSED = "LOAN_DISBURSED";
  public static final String JENIS_PPKA_AWAL = "PPKA_AWAL";
  public static final String JENIS_PAIR1_BIAYA = "PAIR1_BIAYA";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "loan_contract_id", nullable = false)
  private Long loanContractId;

  @Column(name = "otorisasi_request_id")
  private Long otorisasiRequestId;

  @Column(nullable = false, length = 32)
  private String jenis;

  @Column(length = 255)
  private String keterangan;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal nominal;

  @Column(name = "coa_debet_id")
  private Long coaDebetId;

  @Column(name = "coa_kredit_id")
  private Long coaKreditId;

  @Column(name = "meta_json")
  private String metaJson;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(nullable = false)
  private boolean reversed = false;

  public Long getId() {
    return id;
  }

  public Long getLoanContractId() {
    return loanContractId;
  }

  public void setLoanContractId(Long loanContractId) {
    this.loanContractId = loanContractId;
  }

  public Long getOtorisasiRequestId() {
    return otorisasiRequestId;
  }

  public void setOtorisasiRequestId(Long otorisasiRequestId) {
    this.otorisasiRequestId = otorisasiRequestId;
  }

  public String getJenis() {
    return jenis;
  }

  public void setJenis(String jenis) {
    this.jenis = jenis;
  }

  public String getKeterangan() {
    return keterangan;
  }

  public void setKeterangan(String keterangan) {
    this.keterangan = keterangan;
  }

  public BigDecimal getNominal() {
    return nominal;
  }

  public void setNominal(BigDecimal nominal) {
    this.nominal = nominal;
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

  public String getMetaJson() {
    return metaJson;
  }

  public void setMetaJson(String metaJson) {
    this.metaJson = metaJson;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public boolean isReversed() {
    return reversed;
  }

  public void setReversed(boolean reversed) {
    this.reversed = reversed;
  }
}
