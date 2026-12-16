package com.motokredit.pembukuan.rincianaba.domain;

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
@Table(name = "rincian_aba")
public class RincianAba {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "coa_id", nullable = false)
  private Long coaId;

  @Column(nullable = false, length = 16)
  private String jenis = RincianAbaJenis.TABUNGAN;

  @Column(name = "nomor_rekening", nullable = false, length = 64)
  private String nomorRekening;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal nominal = BigDecimal.ZERO;

  @Column(name = "bunga_pa", nullable = false, precision = 8, scale = 4)
  private BigDecimal bungaPa;

  @Column(name = "tanggal_buka", nullable = false)
  private LocalDate tanggalBuka;

  /** Tenor dalam bulan — wajib untuk DEPOSITO; null untuk Tabungan/Giro. */
  @Column(name = "jangka_waktu_bulan")
  private Integer jangkaWaktuBulan;

  @Column(name = "tanggal_jatuh_tempo")
  private LocalDate tanggalJatuhTempo;

  @Column(name = "keterangan_sistem", columnDefinition = "TEXT")
  private String keteranganSistem;

  @Column(name = "keterangan_user", columnDefinition = "TEXT")
  private String keteranganUser;

  @Column(nullable = false, length = 16)
  private String status = RincianAbaStatus.AKTIF;

  @Column(name = "source_txn_type", length = 64)
  private String sourceTxnType;

  @Column(name = "source_txn_id")
  private Long sourceTxnId;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  @Column(name = "created_by")
  private Long createdBy;

  @Column(name = "updated_by")
  private Long updatedBy;

  /**
   * Cap cabang kartu = tag cabang baris Debet pembukaan/penempatan (Ledger Lokal). Sumber dana di
   * Kredit boleh beda cabang; gate mutasi tetap membandingkan ke home pengaju.
   */
  @Column(name = "kode_cabang", nullable = false, length = 3)
  private String kodeCabang = "001";

  public Long getId() {
    return id;
  }

  public Long getCoaId() {
    return coaId;
  }

  public void setCoaId(Long coaId) {
    this.coaId = coaId;
  }

  public String getJenis() {
    return jenis;
  }

  public void setJenis(String jenis) {
    this.jenis = jenis;
  }

  public String getNomorRekening() {
    return nomorRekening;
  }

  public void setNomorRekening(String nomorRekening) {
    this.nomorRekening = nomorRekening;
  }

  public BigDecimal getNominal() {
    return nominal;
  }

  public void setNominal(BigDecimal nominal) {
    this.nominal = nominal;
  }

  public BigDecimal getBungaPa() {
    return bungaPa;
  }

  public void setBungaPa(BigDecimal bungaPa) {
    this.bungaPa = bungaPa;
  }

  public LocalDate getTanggalBuka() {
    return tanggalBuka;
  }

  public void setTanggalBuka(LocalDate tanggalBuka) {
    this.tanggalBuka = tanggalBuka;
  }

  public Integer getJangkaWaktuBulan() {
    return jangkaWaktuBulan;
  }

  public void setJangkaWaktuBulan(Integer jangkaWaktuBulan) {
    this.jangkaWaktuBulan = jangkaWaktuBulan;
  }

  public LocalDate getTanggalJatuhTempo() {
    return tanggalJatuhTempo;
  }

  public void setTanggalJatuhTempo(LocalDate tanggalJatuhTempo) {
    this.tanggalJatuhTempo = tanggalJatuhTempo;
  }

  public String getKeteranganSistem() {
    return keteranganSistem;
  }

  public void setKeteranganSistem(String keteranganSistem) {
    this.keteranganSistem = keteranganSistem;
  }

  public String getKeteranganUser() {
    return keteranganUser;
  }

  public void setKeteranganUser(String keteranganUser) {
    this.keteranganUser = keteranganUser;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public String getSourceTxnType() {
    return sourceTxnType;
  }

  public void setSourceTxnType(String sourceTxnType) {
    this.sourceTxnType = sourceTxnType;
  }

  public Long getSourceTxnId() {
    return sourceTxnId;
  }

  public void setSourceTxnId(Long sourceTxnId) {
    this.sourceTxnId = sourceTxnId;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public Long getCreatedBy() {
    return createdBy;
  }

  public void setCreatedBy(Long createdBy) {
    this.createdBy = createdBy;
  }

  public Long getUpdatedBy() {
    return updatedBy;
  }

  public void setUpdatedBy(Long updatedBy) {
    this.updatedBy = updatedBy;
  }

  public String getKodeCabang() {
    return kodeCabang;
  }

  public void setKodeCabang(String kodeCabang) {
    this.kodeCabang = kodeCabang;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }

  public boolean isAktif() {
    return RincianAbaStatus.AKTIF.equals(status);
  }
}
