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
@Table(name = "transaksi_expenses")
public class TransaksiExpense {

  public static final String STATUS_POSTED = "POSTED";
  public static final String STATUS_REVERSED = "REVERSED";
  public static final String CHANNEL_TITIPAN = "TITIPAN";
  public static final String CHANNEL_TUNAI = "TUNAI";
  public static final String CHANNEL_NON_TUNAI = "NON_TUNAI";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "loan_contract_id")
  private Long loanContractId;

  @Column(name = "user_transaksi_id", nullable = false)
  private Long userTransaksiId;

  @Column(name = "nomor_rekening_kredit", length = 32)
  private String nomorRekeningKredit;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal nominal;

  @Column(nullable = false, length = 16)
  private String channel;

  @Column(nullable = false, length = 1000)
  private String keterangan;

  @Column(name = "tanggal_transaksi", nullable = false)
  private LocalDate tanggalTransaksi;

  @Column(nullable = false, length = 16)
  private String status = STATUS_POSTED;

  /** Leaf bebas — sisi Debet jurnal biaya. */
  @Column(name = "coa_debit_id")
  private Long coaDebitId;

  /** Channel (Titipan / bank / Kas Teller) — sisi Kredit jurnal biaya. */
  @Column(name = "coa_credit_id")
  private Long coaCreditId;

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

  public Long getLoanContractId() {
    return loanContractId;
  }

  public void setLoanContractId(Long loanContractId) {
    this.loanContractId = loanContractId;
  }

  public Long getUserTransaksiId() {
    return userTransaksiId;
  }

  public void setUserTransaksiId(Long userTransaksiId) {
    this.userTransaksiId = userTransaksiId;
  }

  public String getNomorRekeningKredit() {
    return nomorRekeningKredit;
  }

  public void setNomorRekeningKredit(String nomorRekeningKredit) {
    this.nomorRekeningKredit = nomorRekeningKredit;
  }

  public BigDecimal getNominal() {
    return nominal;
  }

  public void setNominal(BigDecimal nominal) {
    this.nominal = nominal;
  }

  public String getChannel() {
    return channel;
  }

  public void setChannel(String channel) {
    this.channel = channel;
  }

  public String getKeterangan() {
    return keterangan;
  }

  public void setKeterangan(String keterangan) {
    this.keterangan = keterangan;
  }

  public LocalDate getTanggalTransaksi() {
    return tanggalTransaksi;
  }

  public void setTanggalTransaksi(LocalDate tanggalTransaksi) {
    this.tanggalTransaksi = tanggalTransaksi;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public Long getCoaDebitId() {
    return coaDebitId;
  }

  public void setCoaDebitId(Long coaDebitId) {
    this.coaDebitId = coaDebitId;
  }

  public Long getCoaCreditId() {
    return coaCreditId;
  }

  public void setCoaCreditId(Long coaCreditId) {
    this.coaCreditId = coaCreditId;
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
