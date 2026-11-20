package com.motokredit.bap.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "bap_model_state")
public class BapModelState {

  public static final short SINGLETON_ID = 1;
  public static final String IDLE = "IDLE";
  public static final String RUNNING = "RUNNING";
  public static final String FAILED = "FAILED";

  @Id private Short id = SINGLETON_ID;

  @Column(name = "model_version", nullable = false)
  private int modelVersion;

  @Column(name = "model_relative_path", length = 512)
  private String modelRelativePath;

  @Column(name = "train_status", nullable = false, length = 16)
  private String trainStatus = IDLE;

  @Column(name = "train_start")
  private Instant trainStart;

  @Column(name = "train_finish")
  private Instant trainFinish;

  @Column(name = "train_error", length = 500)
  private String trainError;

  @Column(name = "train_source", length = 16)
  private String trainSource;

  @Column(name = "train_lookback")
  private Integer trainLookback;

  @Column(name = "cek_interval_menit", nullable = false)
  private int cekIntervalMenit = 10;

  @Column(name = "cek_hari_kerja", nullable = false)
  private int cekHariKerja = 3;

  @Column(name = "last_cek_at")
  private Instant lastCekAt;

  public Short getId() {
    return id;
  }

  public int getModelVersion() {
    return modelVersion;
  }

  public void setModelVersion(int modelVersion) {
    this.modelVersion = modelVersion;
  }

  public String getModelRelativePath() {
    return modelRelativePath;
  }

  public void setModelRelativePath(String modelRelativePath) {
    this.modelRelativePath = modelRelativePath;
  }

  public String getTrainStatus() {
    return trainStatus;
  }

  public void setTrainStatus(String trainStatus) {
    this.trainStatus = trainStatus;
  }

  public Instant getTrainStart() {
    return trainStart;
  }

  public void setTrainStart(Instant trainStart) {
    this.trainStart = trainStart;
  }

  public Instant getTrainFinish() {
    return trainFinish;
  }

  public void setTrainFinish(Instant trainFinish) {
    this.trainFinish = trainFinish;
  }

  public String getTrainError() {
    return trainError;
  }

  public void setTrainError(String trainError) {
    this.trainError = trainError;
  }

  public String getTrainSource() {
    return trainSource;
  }

  public void setTrainSource(String trainSource) {
    this.trainSource = trainSource;
  }

  public Integer getTrainLookback() {
    return trainLookback;
  }

  public void setTrainLookback(Integer trainLookback) {
    this.trainLookback = trainLookback;
  }

  public int getCekIntervalMenit() {
    return cekIntervalMenit;
  }

  public void setCekIntervalMenit(int cekIntervalMenit) {
    this.cekIntervalMenit = cekIntervalMenit;
  }

  public int getCekHariKerja() {
    return cekHariKerja;
  }

  public void setCekHariKerja(int cekHariKerja) {
    this.cekHariKerja = cekHariKerja;
  }

  public Instant getLastCekAt() {
    return lastCekAt;
  }

  public void setLastCekAt(Instant lastCekAt) {
    this.lastCekAt = lastCekAt;
  }
}
