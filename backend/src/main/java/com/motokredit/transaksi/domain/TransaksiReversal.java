package com.motokredit.transaksi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "transaksi_reversals")
public class TransaksiReversal {

  public static final String STATUS_MENUNGGU_OTOR = "MENUNGGU_OTOR";
  public static final String STATUS_POSTED = "POSTED";
  public static final String STATUS_DITOLAK = "DITOLAK";
  public static final String STATUS_REVISI = "REVISI";
  public static final String STATUS_DIBATALKAN = "DIBATALKAN";

  public static final String SRC_DEPOSIT = "TRANSAKSI_DEPOSIT";
  public static final String SRC_WITHDRAWAL = "TRANSAKSI_WITHDRAWAL";
  public static final String SRC_TRANSFER = "TRANSAKSI_TRANSFER";
  public static final String SRC_INCOME = "TRANSAKSI_INCOME";
  public static final String SRC_EXPENSE = "TRANSAKSI_EXPENSE";
  public static final String SRC_KAS_KASANAH = "TRANSAKSI_KAS_KASANAH";
  public static final String SRC_LEDGER_LOKAL = "TRANSAKSI_LEDGER_LOKAL";
  /** Jurnal sumber memakai {@code EARLY_PAYOFF}; samakan agar mirror memuat semua jurnal payoff. */
  public static final String SRC_EARLY_PAYOFF = "EARLY_PAYOFF";
  public static final String JENIS_PELUNASAN_DIPERCEPAT = "PELUNASAN_DIPERCEPAT";
  /** Jurnal sumber memakai {@code LOAN_ACTIVATION}; {@code source_id} = loan_contracts.id. */
  public static final String SRC_LOAN_ACTIVATION = "LOAN_ACTIVATION";
  public static final String JENIS_DROPPING = "DROPPING";
  public static final String SRC_TRANSAKSI_PERSEDIAAN = "TRANSAKSI_PERSEDIAAN";
  public static final String SRC_PERSEDIAAN_ADJUST = "PERSEDIAAN_ADJUST";
  public static final String SRC_PERSEDIAAN_CONVERT = "PERSEDIAAN_CONVERT";
  public static final String SRC_PERSEDIAAN_MUTASI = "PERSEDIAAN_MUTASI";
  public static final String JENIS_PERSEDIAAN_PENGADAAN = "PERSEDIAAN_PENGADAAN";
  public static final String JENIS_PERSEDIAAN_PENGKINIAN = "PERSEDIAAN_PENGKINIAN";
  public static final String JENIS_PERSEDIAAN_CONVERT = "PERSEDIAAN_CONVERT";
  public static final String JENIS_PERSEDIAAN_MUTASI = "PERSEDIAAN_MUTASI";
  public static final String SRC_TRANSAKSI_INVENTARIS = "TRANSAKSI_INVENTARIS";
  /** {@code source_id} = inventaris_penyelesaian_jejak.id, bukan id inventaris. */
  public static final String SRC_INVENTARIS_SETTLE = "INVENTARIS_SETTLE";
  public static final String SRC_TRANSAKSI_BDD = "TRANSAKSI_BDD";
  public static final String JENIS_INVENTARIS_PENGADAAN = "INVENTARIS_PENGADAAN";
  public static final String JENIS_INVENTARIS_PENYELESAIAN = "INVENTARIS_PENYELESAIAN";
  public static final String JENIS_BDD_PENGADAAN = "BDD_PENGADAAN";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "txn_code", nullable = false, length = 2)
  private String txnCode = TransaksiTxnCodes.REVERSAL;

  @Column(name = "kode_transaksi", nullable = false, length = 16)
  private String kodeTransaksi;

  /** XX teller; null untuk jenis non-teller (phase berikutnya). */
  @Column(name = "source_txn_code", length = 2)
  private String sourceTxnCode;

  @Column(name = "source_table", nullable = false, length = 32)
  private String sourceTable;

  @Column(name = "source_id", nullable = false)
  private Long sourceId;

  /** Kode 16 digit teller; identifier tampilan jenis lain (norek / id) boleh lebih panjang. */
  @Column(name = "source_kode_transaksi", length = 64)
  private String sourceKodeTransaksi;

  @Column(name = "user_pengaju_id", nullable = false)
  private Long userPengajuId;

  @Column(name = "loan_contract_id")
  private Long loanContractId;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal nominal;

  @Column(nullable = false, length = 1000)
  private String alasan;

  @Column(nullable = false, length = 16)
  private String status;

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

  public String getSourceTxnCode() {
    return sourceTxnCode;
  }

  public void setSourceTxnCode(String sourceTxnCode) {
    this.sourceTxnCode = sourceTxnCode;
  }

  public String getSourceTable() {
    return sourceTable;
  }

  public void setSourceTable(String sourceTable) {
    this.sourceTable = sourceTable;
  }

  public Long getSourceId() {
    return sourceId;
  }

  public void setSourceId(Long sourceId) {
    this.sourceId = sourceId;
  }

  public String getSourceKodeTransaksi() {
    return sourceKodeTransaksi;
  }

  public void setSourceKodeTransaksi(String sourceKodeTransaksi) {
    this.sourceKodeTransaksi = sourceKodeTransaksi;
  }

  public Long getUserPengajuId() {
    return userPengajuId;
  }

  public void setUserPengajuId(Long userPengajuId) {
    this.userPengajuId = userPengajuId;
  }

  public Long getLoanContractId() {
    return loanContractId;
  }

  public void setLoanContractId(Long loanContractId) {
    this.loanContractId = loanContractId;
  }

  public BigDecimal getNominal() {
    return nominal;
  }

  public void setNominal(BigDecimal nominal) {
    this.nominal = nominal;
  }

  public String getAlasan() {
    return alasan;
  }

  public void setAlasan(String alasan) {
    this.alasan = alasan;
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
