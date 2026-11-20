package com.motokredit.collector.domain;

import com.motokredit.collector.service.CollectorKol;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "collector_settings")
public class CollectorSettings {

  public static final short SINGLETON_ID = 1;

  @Id
  private Short id = SINGLETON_ID;

  @Column(name = "pool_x", nullable = false)
  private int poolX = 1;

  @Column(name = "pool_kol_l", nullable = false)
  private boolean poolKolL;

  @Column(name = "pool_kol_dpk", nullable = false)
  private boolean poolKolDpk = true;

  @Column(name = "pool_kol_kl", nullable = false)
  private boolean poolKolKl = true;

  @Column(name = "pool_kol_d", nullable = false)
  private boolean poolKolD = true;

  @Column(name = "pool_kol_m", nullable = false)
  private boolean poolKolM = true;

  @Column(name = "setoran_on", nullable = false)
  private boolean setoranOn = true;

  @Column(name = "setoran_x", nullable = false)
  private int setoranX = 1;

  @Column(name = "setoran_kol_l", nullable = false)
  private boolean setoranKolL;

  @Column(name = "setoran_kol_dpk", nullable = false)
  private boolean setoranKolDpk = true;

  @Column(name = "setoran_kol_kl", nullable = false)
  private boolean setoranKolKl = true;

  @Column(name = "setoran_kol_d", nullable = false)
  private boolean setoranKolD = true;

  @Column(name = "setoran_kol_m", nullable = false)
  private boolean setoranKolM = true;

  @Column(name = "npl_on", nullable = false)
  private boolean nplOn = true;

  @Column(name = "npl_xmin", nullable = false)
  private int nplXmin = 80;

  @Column(name = "npl_w", nullable = false)
  private int nplW = 10;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Short getId() {
    return id;
  }

  public int getPoolX() {
    return poolX;
  }

  public void setPoolX(int poolX) {
    this.poolX = poolX;
  }

  public boolean isPoolKolL() {
    return poolKolL;
  }

  public void setPoolKolL(boolean poolKolL) {
    this.poolKolL = poolKolL;
  }

  public boolean isPoolKolDpk() {
    return poolKolDpk;
  }

  public void setPoolKolDpk(boolean poolKolDpk) {
    this.poolKolDpk = poolKolDpk;
  }

  public boolean isPoolKolKl() {
    return poolKolKl;
  }

  public void setPoolKolKl(boolean poolKolKl) {
    this.poolKolKl = poolKolKl;
  }

  public boolean isPoolKolD() {
    return poolKolD;
  }

  public void setPoolKolD(boolean poolKolD) {
    this.poolKolD = poolKolD;
  }

  public boolean isPoolKolM() {
    return poolKolM;
  }

  public void setPoolKolM(boolean poolKolM) {
    this.poolKolM = poolKolM;
  }

  public boolean isSetoranOn() {
    return setoranOn;
  }

  public void setSetoranOn(boolean setoranOn) {
    this.setoranOn = setoranOn;
  }

  public int getSetoranX() {
    return setoranX;
  }

  public void setSetoranX(int setoranX) {
    this.setoranX = setoranX;
  }

  public boolean isSetoranKolL() {
    return setoranKolL;
  }

  public void setSetoranKolL(boolean setoranKolL) {
    this.setoranKolL = setoranKolL;
  }

  public boolean isSetoranKolDpk() {
    return setoranKolDpk;
  }

  public void setSetoranKolDpk(boolean setoranKolDpk) {
    this.setoranKolDpk = setoranKolDpk;
  }

  public boolean isSetoranKolKl() {
    return setoranKolKl;
  }

  public void setSetoranKolKl(boolean setoranKolKl) {
    this.setoranKolKl = setoranKolKl;
  }

  public boolean isSetoranKolD() {
    return setoranKolD;
  }

  public void setSetoranKolD(boolean setoranKolD) {
    this.setoranKolD = setoranKolD;
  }

  public boolean isSetoranKolM() {
    return setoranKolM;
  }

  public void setSetoranKolM(boolean setoranKolM) {
    this.setoranKolM = setoranKolM;
  }

  public boolean isNplOn() {
    return nplOn;
  }

  public void setNplOn(boolean nplOn) {
    this.nplOn = nplOn;
  }

  public int getNplXmin() {
    return nplXmin;
  }

  public void setNplXmin(int nplXmin) {
    this.nplXmin = nplXmin;
  }

  public int getNplW() {
    return nplW;
  }

  public void setNplW(int nplW) {
    this.nplW = nplW;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void setUpdatedAt(Instant updatedAt) {
    this.updatedAt = updatedAt;
  }

  public CollectorKol.Flags poolKol() {
    return new CollectorKol.Flags(poolKolL, poolKolDpk, poolKolKl, poolKolD, poolKolM);
  }

  public CollectorKol.Flags setoranKol() {
    return new CollectorKol.Flags(setoranKolL, setoranKolDpk, setoranKolKl, setoranKolD, setoranKolM);
  }
}
