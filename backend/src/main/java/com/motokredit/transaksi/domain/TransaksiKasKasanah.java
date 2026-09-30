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
@Table(name = "transaksi_kas_kasanah")
public class TransaksiKasKasanah {

  public static final String STATUS_POSTED = "POSTED";
  public static final String STATUS_REVERSED = "REVERSED";
  public static final String JENIS_PENERIMAAN = "PENERIMAAN";
  public static final String JENIS_PENGEMBALIAN = "PENGEMBALIAN";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_transaksi_id", nullable = false)
  private Long userTransaksiId;

  @Column(nullable = false, length = 16)
  private String jenis;

  @Column(name = "txn_code", nullable = false, length = 2)
  private String txnCode;

  @Column(name = "kode_transaksi", length = 16)
  private String kodeTransaksi;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal nominal;

  @Column(nullable = false, length = 1000)
  private String keterangan;

  @Column(name = "tanggal_transaksi", nullable = false)
  private LocalDate tanggalTransaksi;

  @Column(nullable = false, length = 16)
  private String status = STATUS_POSTED;

  @Column(name = "coa_debit_id")
  private Long coaDebitId;

  @Column(name = "coa_credit_id")
  private Long coaCreditId;

  @Column(name = "otorisasi_request_id")
  private Long otorisasiRequestId;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getId() {
    return id;
  }

  public Long getUserTransaksiId() {
    return userTransaksiId;
  }

  public void setUserTransaksiId(Long userTransaksiId) {
    this.userTransaksiId = userTransaksiId;
  }

  public String getJenis() {
    return jenis;
  }

  public void setJenis(String jenis) {
    this.jenis = jenis;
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
