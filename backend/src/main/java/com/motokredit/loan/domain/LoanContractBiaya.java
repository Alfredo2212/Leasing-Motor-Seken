package com.motokredit.loan.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "loan_contract_biaya")
public class LoanContractBiaya {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "loan_contract_id", nullable = false)
  private LoanContract loanContract;

  @Column(nullable = false, length = 128)
  private String nama;

  @Column(name = "master_kredit_jenis_biaya_id")
  private Long masterKreditJenisBiayaId;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal nominal = BigDecimal.ZERO;

  @Column(nullable = false)
  private int urutan = 0;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  public Long getId() {
    return id;
  }

  public LoanContract getLoanContract() {
    return loanContract;
  }

  public void setLoanContract(LoanContract loanContract) {
    this.loanContract = loanContract;
  }

  public String getNama() {
    return nama;
  }

  public void setNama(String nama) {
    this.nama = nama;
  }

  public Long getMasterKreditJenisBiayaId() {
    return masterKreditJenisBiayaId;
  }

  public void setMasterKreditJenisBiayaId(Long masterKreditJenisBiayaId) {
    this.masterKreditJenisBiayaId = masterKreditJenisBiayaId;
  }

  public BigDecimal getNominal() {
    return nominal;
  }

  public void setNominal(BigDecimal nominal) {
    this.nominal = nominal;
  }

  public int getUrutan() {
    return urutan;
  }

  public void setUrutan(int urutan) {
    this.urutan = urutan;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
