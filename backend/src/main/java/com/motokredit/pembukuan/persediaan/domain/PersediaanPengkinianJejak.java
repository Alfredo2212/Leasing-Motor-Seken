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
@Table(name = "persediaan_pengkinian_jejak")
public class PersediaanPengkinianJejak {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "persediaan_id", nullable = false)
  private Long persediaanId;

  @Column(name = "harga_lama", precision = 18, scale = 2)
  private BigDecimal hargaLama;

  @Column(name = "harga_baru", precision = 18, scale = 2)
  private BigDecimal hargaBaru;

  @Column(name = "field_sebelum_json", columnDefinition = "TEXT")
  private String fieldSebelumJson;

  @Column(name = "foto_berubah", nullable = false)
  private boolean fotoBerubah;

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

  public BigDecimal getHargaLama() {
    return hargaLama;
  }

  public void setHargaLama(BigDecimal hargaLama) {
    this.hargaLama = hargaLama;
  }

  public BigDecimal getHargaBaru() {
    return hargaBaru;
  }

  public void setHargaBaru(BigDecimal hargaBaru) {
    this.hargaBaru = hargaBaru;
  }

  public String getFieldSebelumJson() {
    return fieldSebelumJson;
  }

  public void setFieldSebelumJson(String fieldSebelumJson) {
    this.fieldSebelumJson = fieldSebelumJson;
  }

  public boolean isFotoBerubah() {
    return fotoBerubah;
  }

  public void setFotoBerubah(boolean fotoBerubah) {
    this.fotoBerubah = fotoBerubah;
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
