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

/** Snapshot baris angsuran setelah langkah EOD (1)–(5), sebelum D+1 — §13.2 E / Section 4B.5. */
@Entity
@Table(name = "installment_eod_snapshots")
public class InstallmentEodSnapshot {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "eod_run_id", nullable = false)
  private Long eodRunId;

  @Column(name = "business_date", nullable = false)
  private LocalDate businessDate;

  @Column(name = "loan_contract_id", nullable = false)
  private Long loanContractId;

  @Column(name = "installment_schedule_id", nullable = false)
  private Long installmentScheduleId;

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

  @Column(name = "sisa_pokok", nullable = false, precision = 18, scale = 2)
  private BigDecimal sisaPokok;

  @Column(name = "sisa_bunga", nullable = false, precision = 18, scale = 2)
  private BigDecimal sisaBunga;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal denda;

  @Column(name = "hari_tunggak", nullable = false)
  private int hariTunggak;

  @Column(name = "hari_tunggak_libur", nullable = false)
  private int hariTunggakLibur;

  @Column(nullable = false, length = 16)
  private String status;

  @Column(name = "kol_saat_itu")
  private Short kolSaatItu;

  /** KOL CIF pada saat snapshot EOD (denormalisasi dari loan_contracts.kol_cif). */
  @Column(name = "kol_cif_saat_itu")
  private Short kolCifSaatItu;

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

  public Long getInstallmentScheduleId() {
    return installmentScheduleId;
  }

  public void setInstallmentScheduleId(Long installmentScheduleId) {
    this.installmentScheduleId = installmentScheduleId;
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

  public Instant getCreatedAt() {
    return createdAt;
  }
}
