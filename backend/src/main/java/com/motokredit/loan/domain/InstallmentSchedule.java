package com.motokredit.loan.domain;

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
@Table(name = "installment_schedules")
public class InstallmentSchedule {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "loan_contract_id", nullable = false)
  private Long loanContractId;

  @Column(name = "no_angsuran", nullable = false)
  private int noAngsuran;

  @Column(name = "tgl_jatuh_tempo", nullable = false)
  private LocalDate tglJatuhTempo;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal pokok;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal bunga;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal total;

  /** Sisa pokok belum terdebet (awal = pokok). Section 4B.2. */
  @Column(name = "sisa_pokok", nullable = false, precision = 18, scale = 2)
  private BigDecimal sisaPokok = BigDecimal.ZERO;

  /** Sisa bunga belum terdebet (awal = bunga). Section 4B.2. */
  @Column(name = "sisa_bunga", nullable = false, precision = 18, scale = 2)
  private BigDecimal sisaBunga = BigDecimal.ZERO;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal denda = BigDecimal.ZERO;

  @Column(name = "hari_tunggak", nullable = false)
  private int hariTunggak = 0;

  @Column(name = "hari_tunggak_libur", nullable = false)
  private int hariTunggakLibur = 0;

  @Column(nullable = false, length = 16)
  private String status;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  public Long getId() {
    return id;
  }

  public Long getLoanContractId() {
    return loanContractId;
  }

  public void setLoanContractId(Long loanContractId) {
    this.loanContractId = loanContractId;
  }

  public int getNoAngsuran() {
    return noAngsuran;
  }

  public void setNoAngsuran(int noAngsuran) {
    this.noAngsuran = noAngsuran;
  }

  public LocalDate getTglJatuhTempo() {
    return tglJatuhTempo;
  }

  public void setTglJatuhTempo(LocalDate tglJatuhTempo) {
    this.tglJatuhTempo = tglJatuhTempo;
  }

  public BigDecimal getPokok() {
    return pokok;
  }

  public void setPokok(BigDecimal pokok) {
    this.pokok = pokok;
  }

  public BigDecimal getBunga() {
    return bunga;
  }

  public void setBunga(BigDecimal bunga) {
    this.bunga = bunga;
  }

  public BigDecimal getTotal() {
    return total;
  }

  public void setTotal(BigDecimal total) {
    this.total = total;
  }

  public BigDecimal getSisaPokok() {
    return sisaPokok;
  }

  public void setSisaPokok(BigDecimal sisaPokok) {
    this.sisaPokok = sisaPokok;
  }

  public BigDecimal getSisaBunga() {
    return sisaBunga;
  }

  public void setSisaBunga(BigDecimal sisaBunga) {
    this.sisaBunga = sisaBunga;
  }

  public BigDecimal getDenda() {
    return denda;
  }

  public void setDenda(BigDecimal denda) {
    this.denda = denda;
  }

  public int getHariTunggak() {
    return hariTunggak;
  }

  public void setHariTunggak(int hariTunggak) {
    this.hariTunggak = hariTunggak;
  }

  public int getHariTunggakLibur() {
    return hariTunggakLibur;
  }

  public void setHariTunggakLibur(int hariTunggakLibur) {
    this.hariTunggakLibur = hariTunggakLibur;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
