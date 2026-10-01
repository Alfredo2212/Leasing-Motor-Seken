package com.motokredit.eod.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "system_business_date")
public class SystemBusinessDate {

  @Id
  private Short id = 1;

  public static final String DAY_OPEN = "OPEN";
  public static final String DAY_CLOSED = "CLOSED";

  @Column(name = "business_date", nullable = false)
  private LocalDate businessDate;

  /** OPEN = transaksi boleh; CLOSED = setelah EOD, menunggu Start of Day. */
  @Column(name = "day_status", nullable = false, length = 16)
  private String dayStatus = DAY_OPEN;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Short getId() {
    return id;
  }

  public LocalDate getBusinessDate() {
    return businessDate;
  }

  public void setBusinessDate(LocalDate businessDate) {
    this.businessDate = businessDate;
  }

  public String getDayStatus() {
    return dayStatus;
  }

  public void setDayStatus(String dayStatus) {
    this.dayStatus = dayStatus;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
