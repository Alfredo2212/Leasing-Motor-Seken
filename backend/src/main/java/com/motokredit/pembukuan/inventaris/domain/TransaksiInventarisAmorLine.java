package com.motokredit.pembukuan.inventaris.domain;

import com.motokredit.pembukuan.amor.AmorLineStatuses;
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
@Table(name = "transaksi_inventaris_amor_lines")
public class TransaksiInventarisAmorLine {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "transaksi_inventaris_id", nullable = false)
  private Long transaksiInventarisId;

  @Column(name = "no_bulan", nullable = false)
  private int noBulan;

  @Column(name = "tgl_jatuh_tempo", nullable = false)
  private LocalDate tglJatuhTempo;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal nominal;

  @Column(nullable = false, length = 16)
  private String status = AmorLineStatuses.PENDING;

  @Column(name = "journal_entry_id")
  private Long journalEntryId;

  @Column(name = "eod_run_id")
  private Long eodRunId;

  @Column(name = "posted_at")
  private Instant postedAt;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  public Long getId() {
    return id;
  }

  public Long getTransaksiInventarisId() {
    return transaksiInventarisId;
  }

  public void setTransaksiInventarisId(Long transaksiInventarisId) {
    this.transaksiInventarisId = transaksiInventarisId;
  }

  public int getNoBulan() {
    return noBulan;
  }

  public void setNoBulan(int noBulan) {
    this.noBulan = noBulan;
  }

  public LocalDate getTglJatuhTempo() {
    return tglJatuhTempo;
  }

  public void setTglJatuhTempo(LocalDate tglJatuhTempo) {
    this.tglJatuhTempo = tglJatuhTempo;
  }

  public BigDecimal getNominal() {
    return nominal;
  }

  public void setNominal(BigDecimal nominal) {
    this.nominal = nominal;
  }

  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public Long getJournalEntryId() {
    return journalEntryId;
  }

  public void setJournalEntryId(Long journalEntryId) {
    this.journalEntryId = journalEntryId;
  }

  public Long getEodRunId() {
    return eodRunId;
  }

  public void setEodRunId(Long eodRunId) {
    this.eodRunId = eodRunId;
  }

  public Instant getPostedAt() {
    return postedAt;
  }

  public void setPostedAt(Instant postedAt) {
    this.postedAt = postedAt;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
