package com.motokredit.master.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "products")
public class Product {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 32)
  private String kode;

  @Column(nullable = false, length = 128)
  private String nama;

  @Column(nullable = false)
  private boolean aktif = true;

  @Column(length = 255)
  private String keterangan;

  /** Arah drop: Dr aset / Cr titipan — bayar/pelunasan = reverse. */
  @Column(name = "pokok_coa_debit_id")
  private Long pokokCoaDebitId;

  @Column(name = "pokok_coa_credit_id")
  private Long pokokCoaCreditId;

  /** Arah pembayaran (auto debet / pelunasan). */
  @Column(name = "bunga_coa_debit_id")
  private Long bungaCoaDebitId;

  @Column(name = "bunga_coa_credit_id")
  private Long bungaCoaCreditId;

  /** Arah pembayaran (auto debet / pelunasan). */
  @Column(name = "denda_coa_debit_id")
  private Long dendaCoaDebitId;

  @Column(name = "denda_coa_credit_id")
  private Long dendaCoaCreditId;

  @Column(name = "mode_bunga_pelunasan", length = 64)
  private String modeBungaPelunasan;

  @Column(name = "mode_penalty_pelunasan", length = 64)
  private String modePenaltyPelunasan;

  @Column(name = "penalty_pct_default", precision = 8, scale = 4)
  private BigDecimal penaltyPctDefault;

  /** Arah pelunasan dipercepat. */
  @Column(name = "penalty_coa_debit_id")
  private Long penaltyCoaDebitId;

  @Column(name = "penalty_coa_credit_id")
  private Long penaltyCoaCreditId;

  @Column(name = "suku_bunga_flat_default", precision = 8, scale = 4)
  private BigDecimal sukuBungaFlatDefault;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Long getId() {
    return id;
  }

  public String getKode() {
    return kode;
  }

  public void setKode(String kode) {
    this.kode = kode;
  }

  public String getNama() {
    return nama;
  }

  public void setNama(String nama) {
    this.nama = nama;
  }

  public boolean isAktif() {
    return aktif;
  }

  public void setAktif(boolean aktif) {
    this.aktif = aktif;
  }

  public String getKeterangan() {
    return keterangan;
  }

  public void setKeterangan(String keterangan) {
    this.keterangan = keterangan;
  }

  public Long getPokokCoaDebitId() {
    return pokokCoaDebitId;
  }

  public void setPokokCoaDebitId(Long pokokCoaDebitId) {
    this.pokokCoaDebitId = pokokCoaDebitId;
  }

  public Long getPokokCoaCreditId() {
    return pokokCoaCreditId;
  }

  public void setPokokCoaCreditId(Long pokokCoaCreditId) {
    this.pokokCoaCreditId = pokokCoaCreditId;
  }

  public Long getBungaCoaDebitId() {
    return bungaCoaDebitId;
  }

  public void setBungaCoaDebitId(Long bungaCoaDebitId) {
    this.bungaCoaDebitId = bungaCoaDebitId;
  }

  public Long getBungaCoaCreditId() {
    return bungaCoaCreditId;
  }

  public void setBungaCoaCreditId(Long bungaCoaCreditId) {
    this.bungaCoaCreditId = bungaCoaCreditId;
  }

  public Long getDendaCoaDebitId() {
    return dendaCoaDebitId;
  }

  public void setDendaCoaDebitId(Long dendaCoaDebitId) {
    this.dendaCoaDebitId = dendaCoaDebitId;
  }

  public Long getDendaCoaCreditId() {
    return dendaCoaCreditId;
  }

  public void setDendaCoaCreditId(Long dendaCoaCreditId) {
    this.dendaCoaCreditId = dendaCoaCreditId;
  }

  public String getModeBungaPelunasan() {
    return modeBungaPelunasan;
  }

  public void setModeBungaPelunasan(String modeBungaPelunasan) {
    this.modeBungaPelunasan = modeBungaPelunasan;
  }

  public String getModePenaltyPelunasan() {
    return modePenaltyPelunasan;
  }

  public void setModePenaltyPelunasan(String modePenaltyPelunasan) {
    this.modePenaltyPelunasan = modePenaltyPelunasan;
  }

  public BigDecimal getPenaltyPctDefault() {
    return penaltyPctDefault;
  }

  public void setPenaltyPctDefault(BigDecimal penaltyPctDefault) {
    this.penaltyPctDefault = penaltyPctDefault;
  }

  public Long getPenaltyCoaDebitId() {
    return penaltyCoaDebitId;
  }

  public void setPenaltyCoaDebitId(Long penaltyCoaDebitId) {
    this.penaltyCoaDebitId = penaltyCoaDebitId;
  }

  public Long getPenaltyCoaCreditId() {
    return penaltyCoaCreditId;
  }

  public void setPenaltyCoaCreditId(Long penaltyCoaCreditId) {
    this.penaltyCoaCreditId = penaltyCoaCreditId;
  }

  public BigDecimal getSukuBungaFlatDefault() {
    return sukuBungaFlatDefault;
  }

  public void setSukuBungaFlatDefault(BigDecimal sukuBungaFlatDefault) {
    this.sukuBungaFlatDefault = sukuBungaFlatDefault;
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

  public boolean isPokokCoaLengkap() {
    return pokokCoaDebitId != null && pokokCoaCreditId != null;
  }

  public boolean isBungaCoaLengkap() {
    return bungaCoaDebitId != null && bungaCoaCreditId != null;
  }

  public boolean isDendaCoaLengkap() {
    return dendaCoaDebitId != null && dendaCoaCreditId != null;
  }

  public boolean isPenaltyCoaLengkap() {
    return penaltyCoaDebitId != null && penaltyCoaCreditId != null;
  }

  public boolean isPelunasanSettingLengkap() {
    return modeBungaPelunasan != null
        && !modeBungaPelunasan.isBlank()
        && modePenaltyPelunasan != null
        && !modePenaltyPelunasan.isBlank()
        && penaltyPctDefault != null
        && isPenaltyCoaLengkap()
        && isPokokCoaLengkap()
        && isBungaCoaLengkap()
        && isDendaCoaLengkap();
  }
}
