package com.motokredit.pembukuan.inventaris.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "inventaris_penyelesaian_jejak")
public class InventarisPenyelesaianJejak {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "transaksi_inventaris_id", nullable = false)
  private Long transaksiInventarisId;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(nullable = false)
  private LocalDate tanggal;

  /** Id baris jadwal yang diubah PENDING → CANCELLED oleh penyelesaian ini. */
  @Column(name = "cancelled_line_ids")
  private String cancelledLineIds;

  @Column(name = "settle_pair2_journal_entry_id")
  private Long settlePair2JournalEntryId;

  @Column(name = "settle_special_journal_entry_id", nullable = false)
  private Long settleSpecialJournalEntryId;

  @Column(nullable = false)
  private boolean reversed;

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

  public String getCancelledLineIds() {
    return cancelledLineIds;
  }

  public void setCancelledLineIds(String cancelledLineIds) {
    this.cancelledLineIds = cancelledLineIds;
  }

  public Long getSettlePair2JournalEntryId() {
    return settlePair2JournalEntryId;
  }

  public void setSettlePair2JournalEntryId(Long settlePair2JournalEntryId) {
    this.settlePair2JournalEntryId = settlePair2JournalEntryId;
  }

  public Long getSettleSpecialJournalEntryId() {
    return settleSpecialJournalEntryId;
  }

  public void setSettleSpecialJournalEntryId(Long settleSpecialJournalEntryId) {
    this.settleSpecialJournalEntryId = settleSpecialJournalEntryId;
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
