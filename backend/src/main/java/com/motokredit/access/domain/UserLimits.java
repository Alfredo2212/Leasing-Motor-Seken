package com.motokredit.access.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "user_limits")
@IdClass(UserLimitsId.class)
public class UserLimits {

  @Id
  @Column(name = "user_id")
  private Long userId;

  @Id
  @Column(name = "kode_cabang", length = 3)
  private String kodeCabang;

  @Column(name = "limit_setoran", precision = 18, scale = 2)
  private BigDecimal limitSetoran;

  @Column(name = "limit_penarikan", precision = 18, scale = 2)
  private BigDecimal limitPenarikan;

  @Column(name = "limit_pemindahbukuan", precision = 18, scale = 2)
  private BigDecimal limitPemindahbukuan;

  @Column(name = "limit_pendapatan", precision = 18, scale = 2)
  private BigDecimal limitPendapatan;

  @Column(name = "limit_biaya", precision = 18, scale = 2)
  private BigDecimal limitBiaya;

  @Column(name = "limit_kas_kasanah", precision = 18, scale = 2)
  private BigDecimal limitKasKasanah;

  @Column(name = "limit_ledger", precision = 18, scale = 2)
  private BigDecimal limitLedger;

  @Column(name = "limit_reversal", precision = 18, scale = 2)
  private BigDecimal limitReversal;

  @Column(name = "limit_inventaris", precision = 18, scale = 2)
  private BigDecimal limitInventaris;

  @Column(name = "limit_bdd", precision = 18, scale = 2)
  private BigDecimal limitBdd;

  @Column(name = "limit_persediaan", precision = 18, scale = 2)
  private BigDecimal limitPersediaan;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  protected UserLimits() {}

  public UserLimits(Long userId, String kodeCabang) {
    this.userId = userId;
    this.kodeCabang = kodeCabang;
  }

  public Long getUserId() {
    return userId;
  }

  public String getKodeCabang() {
    return kodeCabang;
  }

  public BigDecimal getLimitSetoran() {
    return limitSetoran;
  }

  public void setLimitSetoran(BigDecimal limitSetoran) {
    this.limitSetoran = limitSetoran;
  }

  public BigDecimal getLimitPenarikan() {
    return limitPenarikan;
  }

  public void setLimitPenarikan(BigDecimal limitPenarikan) {
    this.limitPenarikan = limitPenarikan;
  }

  public BigDecimal getLimitPemindahbukuan() {
    return limitPemindahbukuan;
  }

  public void setLimitPemindahbukuan(BigDecimal limitPemindahbukuan) {
    this.limitPemindahbukuan = limitPemindahbukuan;
  }

  public BigDecimal getLimitPendapatan() {
    return limitPendapatan;
  }

  public void setLimitPendapatan(BigDecimal limitPendapatan) {
    this.limitPendapatan = limitPendapatan;
  }

  public BigDecimal getLimitBiaya() {
    return limitBiaya;
  }

  public void setLimitBiaya(BigDecimal limitBiaya) {
    this.limitBiaya = limitBiaya;
  }

  public BigDecimal getLimitKasKasanah() {
    return limitKasKasanah;
  }

  public void setLimitKasKasanah(BigDecimal limitKasKasanah) {
    this.limitKasKasanah = limitKasKasanah;
  }

  public BigDecimal getLimitLedger() {
    return limitLedger;
  }

  public void setLimitLedger(BigDecimal limitLedger) {
    this.limitLedger = limitLedger;
  }

  public BigDecimal getLimitReversal() {
    return limitReversal;
  }

  public void setLimitReversal(BigDecimal limitReversal) {
    this.limitReversal = limitReversal;
  }

  public BigDecimal getLimitInventaris() {
    return limitInventaris;
  }

  public void setLimitInventaris(BigDecimal limitInventaris) {
    this.limitInventaris = limitInventaris;
  }

  public BigDecimal getLimitBdd() {
    return limitBdd;
  }

  public void setLimitBdd(BigDecimal limitBdd) {
    this.limitBdd = limitBdd;
  }

  public BigDecimal getLimitPersediaan() {
    return limitPersediaan;
  }

  public void setLimitPersediaan(BigDecimal limitPersediaan) {
    this.limitPersediaan = limitPersediaan;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
