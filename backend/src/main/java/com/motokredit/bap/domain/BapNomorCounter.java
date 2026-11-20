package com.motokredit.bap.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "bap_nomor_counter")
public class BapNomorCounter {

  @Id
  private Integer tahun;

  @Column(name = "last_urut", nullable = false)
  private int lastUrut;

  protected BapNomorCounter() {}

  public BapNomorCounter(Integer tahun, int lastUrut) {
    this.tahun = tahun;
    this.lastUrut = lastUrut;
  }

  public Integer getTahun() {
    return tahun;
  }

  public int getLastUrut() {
    return lastUrut;
  }

  public void setLastUrut(int lastUrut) {
    this.lastUrut = lastUrut;
  }
}
