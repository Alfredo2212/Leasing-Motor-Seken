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
@Table(name = "transaksi_ledger_lokal")
public class TransaksiLedgerLokal {

  public static final String STATUS_POSTED = "POSTED";
  public static final String STATUS_REVERSED = "REVERSED";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_transaksi_id", nullable = false)
  private Long userTransaksiId;

  @Column(name = "txn_code", nullable = false, length = 2)
  private String txnCode = TransaksiTxnCodes.LEDGER_LOKAL;

  @Column(name = "kode_transaksi", length = 16)
  private String kodeTransaksi;

  /** Total = Σ Debet = Σ Kredit. */
  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal nominal;

  @Column(name = "tanggal_transaksi", nullable = false)
  private LocalDate tanggalTransaksi;

  @Column(nullable = false, length = 16)
  private String status = STATUS_POSTED;

  @Column(name = "otorisasi_request_id")
  private Long otorisasiRequestId;

  /**
   * TRUE jika posting ini menulis jejak komplemen di baris (Phase R2). FALSE = data lama; reverse
   * hanya jika state sebelum dapat dipastikan unik.
   */
  @Column(name = "komplemen_jejak_tersimpan", nullable = false)
  private boolean komplemenJejakTersimpan = false;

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

  public boolean isKomplemenJejakTersimpan() {
    return komplemenJejakTersimpan;
  }

  public void setKomplemenJejakTersimpan(boolean komplemenJejakTersimpan) {
    this.komplemenJejakTersimpan = komplemenJejakTersimpan;
  }
}
