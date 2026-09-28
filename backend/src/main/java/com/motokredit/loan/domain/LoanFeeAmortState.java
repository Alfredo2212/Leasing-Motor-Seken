package com.motokredit.loan.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/** State amortisasi per biaya kontrak — Section 4B.3 (§5.12 E). */
@Entity
@Table(name = "loan_fee_amort_states")
public class LoanFeeAmortState {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "loan_contract_id", nullable = false)
  private Long loanContractId;

  @Column(name = "loan_contract_biaya_id", nullable = false)
  private Long loanContractBiayaId;

  @Column(name = "nama_biaya", nullable = false, length = 128)
  private String namaBiaya;

  @Column(name = "nominal_awal", nullable = false, precision = 18, scale = 2)
  private BigDecimal nominalAwal;

  @Column(nullable = false)
  private int tenor;

  @Column(name = "jumlah_step_sudah", nullable = false)
  private int jumlahStepSudah = 0;

  @Column(name = "sisa_belum_diamor", nullable = false, precision = 18, scale = 2)
  private BigDecimal sisaBelumDiamor;

  /** No. angsuran terakhir yang sudah memicu Pair 2 (0 = belum ada). Anti dobel. */
  @Column(name = "baris_jto_terakhir_amor", nullable = false)
  private int barisJtoTerakhirAmor = 0;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }

  public Long getId() {
    return id;
  }

  public Long getLoanContractId() {
    return loanContractId;
  }

  public void setLoanContractId(Long loanContractId) {
    this.loanContractId = loanContractId;
  }

  public Long getLoanContractBiayaId() {
    return loanContractBiayaId;
  }

  public void setLoanContractBiayaId(Long loanContractBiayaId) {
    this.loanContractBiayaId = loanContractBiayaId;
  }

  public String getNamaBiaya() {
    return namaBiaya;
  }

  public void setNamaBiaya(String namaBiaya) {
    this.namaBiaya = namaBiaya;
  }

  public BigDecimal getNominalAwal() {
    return nominalAwal;
  }

  public void setNominalAwal(BigDecimal nominalAwal) {
    this.nominalAwal = nominalAwal;
  }

  public int getTenor() {
    return tenor;
  }

  public void setTenor(int tenor) {
    this.tenor = tenor;
  }

  public int getJumlahStepSudah() {
    return jumlahStepSudah;
  }

  public void setJumlahStepSudah(int jumlahStepSudah) {
    this.jumlahStepSudah = jumlahStepSudah;
  }

  public BigDecimal getSisaBelumDiamor() {
    return sisaBelumDiamor;
  }

  public void setSisaBelumDiamor(BigDecimal sisaBelumDiamor) {
    this.sisaBelumDiamor = sisaBelumDiamor;
  }

  public int getBarisJtoTerakhirAmor() {
    return barisJtoTerakhirAmor;
  }

  public void setBarisJtoTerakhirAmor(int barisJtoTerakhirAmor) {
    this.barisJtoTerakhirAmor = barisJtoTerakhirAmor;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }
}
