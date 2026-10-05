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

/** Audit alokasi pemotongan per baris angsuran — Section 4B.2 (+ pelunasan dipercepat). */
@Entity
@Table(name = "auto_debet_allocations")
public class AutoDebetAllocation {

  public static final String SUMBER_AUTO_DEBET = "AUTO_DEBET";
  public static final String SUMBER_PELUNASAN_DIPERCEPAT = "PELUNASAN_DIPERCEPAT";
  public static final String SUMBER_MANUAL_DEBET = "MANUAL_DEBET";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** Null untuk alokasi di luar EOD (mis. pelunasan dipercepat). */
  @Column(name = "eod_run_id")
  private Long eodRunId;

  @Column(name = "business_date", nullable = false)
  private LocalDate businessDate;

  @Column(name = "loan_contract_id", nullable = false)
  private Long loanContractId;

  @Column(name = "installment_schedule_id", nullable = false)
  private Long installmentScheduleId;

  @Column(name = "no_angsuran", nullable = false)
  private int noAngsuran;

  @Column(name = "kol_saat_itu", nullable = false)
  private short kolSaatItu;

  @Column(name = "urutan_pemotongan", nullable = false, length = 16)
  private String urutanPemotongan;

  @Column(name = "potong_pokok", nullable = false, precision = 18, scale = 2)
  private BigDecimal potongPokok = BigDecimal.ZERO;

  @Column(name = "potong_bunga", nullable = false, precision = 18, scale = 2)
  private BigDecimal potongBunga = BigDecimal.ZERO;

  @Column(name = "potong_denda", nullable = false, precision = 18, scale = 2)
  private BigDecimal potongDenda = BigDecimal.ZERO;

  @Column(name = "total_potong", nullable = false, precision = 18, scale = 2)
  private BigDecimal totalPotong = BigDecimal.ZERO;

  @Column(name = "saldo_titipan_sebelum", nullable = false, precision = 18, scale = 2)
  private BigDecimal saldoTitipanSebelum;

  @Column(name = "saldo_titipan_sesudah", nullable = false, precision = 18, scale = 2)
  private BigDecimal saldoTitipanSesudah;

  @Column(name = "status_baris_sebelum", nullable = false, length = 16)
  private String statusBarisSebelum;

  @Column(name = "status_baris_sesudah", nullable = false, length = 16)
  private String statusBarisSesudah;

  @Column(name = "sumber", nullable = false, length = 32)
  private String sumber = SUMBER_AUTO_DEBET;

  @Column(name = "keterangan", length = 255)
  private String keterangan;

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

  public short getKolSaatItu() {
    return kolSaatItu;
  }

  public void setKolSaatItu(short kolSaatItu) {
    this.kolSaatItu = kolSaatItu;
  }

  public String getUrutanPemotongan() {
    return urutanPemotongan;
  }

  public void setUrutanPemotongan(String urutanPemotongan) {
    this.urutanPemotongan = urutanPemotongan;
  }

  public BigDecimal getPotongPokok() {
    return potongPokok;
  }

  public void setPotongPokok(BigDecimal potongPokok) {
    this.potongPokok = potongPokok;
  }

  public BigDecimal getPotongBunga() {
    return potongBunga;
  }

  public void setPotongBunga(BigDecimal potongBunga) {
    this.potongBunga = potongBunga;
  }

  public BigDecimal getPotongDenda() {
    return potongDenda;
  }

  public void setPotongDenda(BigDecimal potongDenda) {
    this.potongDenda = potongDenda;
  }

  public BigDecimal getTotalPotong() {
    return totalPotong;
  }

  public void setTotalPotong(BigDecimal totalPotong) {
    this.totalPotong = totalPotong;
  }

  public BigDecimal getSaldoTitipanSebelum() {
    return saldoTitipanSebelum;
  }

  public void setSaldoTitipanSebelum(BigDecimal saldoTitipanSebelum) {
    this.saldoTitipanSebelum = saldoTitipanSebelum;
  }

  public BigDecimal getSaldoTitipanSesudah() {
    return saldoTitipanSesudah;
  }

  public void setSaldoTitipanSesudah(BigDecimal saldoTitipanSesudah) {
    this.saldoTitipanSesudah = saldoTitipanSesudah;
  }

  public String getStatusBarisSebelum() {
    return statusBarisSebelum;
  }

  public void setStatusBarisSebelum(String statusBarisSebelum) {
    this.statusBarisSebelum = statusBarisSebelum;
  }

  public String getStatusBarisSesudah() {
    return statusBarisSesudah;
  }

  public void setStatusBarisSesudah(String statusBarisSesudah) {
    this.statusBarisSesudah = statusBarisSesudah;
  }

  public String getSumber() {
    return sumber;
  }

  public void setSumber(String sumber) {
    this.sumber = sumber;
  }

  public String getKeterangan() {
    return keterangan;
  }

  public void setKeterangan(String keterangan) {
    this.keterangan = keterangan;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
