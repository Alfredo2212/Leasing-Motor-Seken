package com.motokredit.scoring.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "scoring_nomor_counter")
public class ScoringNomorCounter {

  @Id
  private Integer tahun;

  @Column(name = "last_urut", nullable = false)
  private int lastUrut;

  protected ScoringNomorCounter() {}

  public ScoringNomorCounter(Integer tahun, int lastUrut) {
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
