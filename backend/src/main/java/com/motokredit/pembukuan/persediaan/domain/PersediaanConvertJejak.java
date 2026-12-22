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
@Table(name = "persediaan_convert_jejak")
public class PersediaanConvertJejak {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "persediaan_id", nullable = false)
  private Long persediaanId;

  @Column(name = "agunan_id")
  private Long agunanId;

  @Column(name = "jalur_titipan", nullable = false)
  private boolean jalurTitipan;

  @Column(name = "loan_contract_id", nullable = false)
  private Long loanContractId;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal harga;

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

  public Long getAgunanId() {
    return agunanId;
  }

  public void setAgunanId(Long agunanId) {
    this.agunanId = agunanId;
  }

  public boolean isJalurTitipan() {
    return jalurTitipan;
  }

  public void setJalurTitipan(boolean jalurTitipan) {
    this.jalurTitipan = jalurTitipan;
  }

  public Long getLoanContractId() {
    return loanContractId;
  }

  public void setLoanContractId(Long loanContractId) {
    this.loanContractId = loanContractId;
  }

  public BigDecimal getHarga() {
    return harga;
  }

  public void setHarga(BigDecimal harga) {
    this.harga = harga;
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
