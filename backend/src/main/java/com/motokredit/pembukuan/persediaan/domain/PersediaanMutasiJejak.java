package com.motokredit.pembukuan.persediaan.domain;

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
@Table(name = "persediaan_mutasi_jejak")
public class PersediaanMutasiJejak {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "persediaan_id", nullable = false)
  private Long persediaanId;

  @Column(nullable = false, length = 16)
  private String arah;

  @Column(name = "qty_delta", nullable = false)
  private Integer qtyDelta;

  @Column(name = "harga_total", nullable = false, precision = 18, scale = 2)
  private BigDecimal hargaTotal;

  @Column(name = "qty_sebelum")
  private Integer qtySebelum;

  @Column(name = "harga_sebelum", precision = 18, scale = 2)
  private BigDecimal hargaSebelum;

  @Column(name = "qty_sesudah")
  private Integer qtySesudah;

  @Column(name = "harga_sesudah", precision = 18, scale = 2)
  private BigDecimal hargaSesudah;

  @Column(name = "journal_entry_id")
  private Long journalEntryId;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(nullable = false)
  private LocalDate tanggal;

  @Column(nullable = false)
  private boolean reversed;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  public Long getId() {
    return id;
  }

  public Long getPersediaanId() {
    return persediaanId;
  }

  public void setPersediaanId(Long persediaanId) {
    this.persediaanId = persediaanId;
  }

  public String getArah() {
    return arah;
  }

  public void setArah(String arah) {
    this.arah = arah;
  }

  public Integer getQtyDelta() {
    return qtyDelta;
  }

  public void setQtyDelta(Integer qtyDelta) {
    this.qtyDelta = qtyDelta;
  }

  public BigDecimal getHargaTotal() {
    return hargaTotal;
  }

  public void setHargaTotal(BigDecimal hargaTotal) {
    this.hargaTotal = hargaTotal;
  }

  public Integer getQtySebelum() {
    return qtySebelum;
  }

  public void setQtySebelum(Integer qtySebelum) {
    this.qtySebelum = qtySebelum;
  }

  public BigDecimal getHargaSebelum() {
    return hargaSebelum;
  }

  public void setHargaSebelum(BigDecimal hargaSebelum) {
    this.hargaSebelum = hargaSebelum;
  }

  public Integer getQtySesudah() {
    return qtySesudah;
  }

  public void setQtySesudah(Integer qtySesudah) {
    this.qtySesudah = qtySesudah;
  }

  public BigDecimal getHargaSesudah() {
    return hargaSesudah;
  }

  public void setHargaSesudah(BigDecimal hargaSesudah) {
    this.hargaSesudah = hargaSesudah;
  }

  public Long getJournalEntryId() {
    return journalEntryId;
  }

  public void setJournalEntryId(Long journalEntryId) {
    this.journalEntryId = journalEntryId;
  }

  public Long getUserId() {
    return userId;
  }

  public void setUserId(Long userId) {
    this.userId = userId;
  }

  public LocalDate getTanggal() {
    return tanggal;
  }

  public void setTanggal(LocalDate tanggal) {
    this.tanggal = tanggal;
  }

  public boolean isReversed() {
    return reversed;
  }

  public void setReversed(boolean reversed) {
    this.reversed = reversed;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
