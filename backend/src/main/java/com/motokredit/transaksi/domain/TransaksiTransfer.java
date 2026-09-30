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
@Table(name = "transaksi_transfers")
public class TransaksiTransfer {

  public static final String STATUS_POSTED = "POSTED";
  public static final String STATUS_REVERSED = "REVERSED";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "loan_contract_id_sumber", nullable = false)
  private Long loanContractIdSumber;

  @Column(name = "loan_contract_id_tujuan", nullable = false)
  private Long loanContractIdTujuan;

  @Column(name = "user_transaksi_id", nullable = false)
  private Long userTransaksiId;

  @Column(name = "nomor_rekening_sumber", nullable = false, length = 32)
  private String nomorRekeningSumber;

  @Column(name = "nomor_rekening_tujuan", nullable = false, length = 32)
  private String nomorRekeningTujuan;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal nominal;

  @Column(nullable = false, length = 1000)
  private String keterangan;

  @Column(name = "tanggal_transfer", nullable = false)
  private LocalDate tanggalTransfer;

  @Column(nullable = false, length = 16)
  private String status = STATUS_POSTED;

  @Column(name = "coa_titipan_id")
  private Long coaTitipanId;

  @Column(name = "otorisasi_request_id")
  private Long otorisasiRequestId;

  @Column(name = "txn_code", length = 2)
  private String txnCode;

  @Column(name = "kode_transaksi", length = 16)
  private String kodeTransaksi;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getId() {
    return id;
  }

  public Long getLoanContractIdSumber() {
    return loanContractIdSumber;
  }

  public void setLoanContractIdSumber(Long loanContractIdSumber) {
    this.loanContractIdSumber = loanContractIdSumber;
  }

  public Long getLoanContractIdTujuan() {
    return loanContractIdTujuan;
  }

  public void setLoanContractIdTujuan(Long loanContractIdTujuan) {
    this.loanContractIdTujuan = loanContractIdTujuan;
  }

  public Long getUserTransaksiId() {
    return userTransaksiId;
  }

  public void setUserTransaksiId(Long userTransaksiId) {
    this.userTransaksiId = userTransaksiId;
  }

  public String getNomorRekeningSumber() {
    return nomorRekeningSumber;
  }

  public void setNomorRekeningSumber(String nomorRekeningSumber) {
    this.nomorRekeningSumber = nomorRekeningSumber;
  }

  public String getNomorRekeningTujuan() {
    return nomorRekeningTujuan;
  }

  public void setNomorRekeningTujuan(String nomorRekeningTujuan) {
    this.nomorRekeningTujuan = nomorRekeningTujuan;
  }

  public BigDecimal getNominal() {
    return nominal;
  }

  public void setNominal(BigDecimal nominal) {
    this.nominal = nominal;
  }

  public String getKeterangan() {
    return keterangan;
  }

  public void setKeterangan(String keterangan) {
    this.keterangan = keterangan;
  }

  public LocalDate getTanggalTransfer() {
    return tanggalTransfer;
  }

  public void setTanggalTransfer(LocalDate tanggalTransfer) {
    this.tanggalTransfer = tanggalTransfer;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public Long getCoaTitipanId() {
    return coaTitipanId;
  }

  public void setCoaTitipanId(Long coaTitipanId) {
    this.coaTitipanId = coaTitipanId;
  }

  public Long getOtorisasiRequestId() {
    return otorisasiRequestId;
  }

  public void setOtorisasiRequestId(Long otorisasiRequestId) {
    this.otorisasiRequestId = otorisasiRequestId;
  }

  public String getTxnCode() {
    return txnCode;
  }

  public void setTxnCode(String txnCode) {
    this.txnCode = txnCode;
  }

  public String getKodeTransaksi() {
    return kodeTransaksi;
  }

  public void setKodeTransaksi(String kodeTransaksi) {
    this.kodeTransaksi = kodeTransaksi;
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
