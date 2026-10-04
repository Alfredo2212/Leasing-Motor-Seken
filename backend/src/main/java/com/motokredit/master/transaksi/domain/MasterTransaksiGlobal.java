package com.motokredit.master.transaksi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "master_transaksi_globals")
public class MasterTransaksiGlobal {

  public static final short SINGLETON_ID = 1;

  @Id
  @Column(name = "id")
  private Short id = SINGLETON_ID;

  @Column(name = "titipan_nasabah_coa_id")
  private Long titipanNasabahCoaId;

  @Column(name = "non_tunai_tabungan_coa_id")
  private Long nonTunaiTabunganCoaId;

  @Column(name = "non_tunai_giro_coa_id")
  private Long nonTunaiGiroCoaId;

  @Column(name = "non_tunai_deposito_coa_id")
  private Long nonTunaiDepositoCoaId;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  @Column(name = "updated_by")
  private Long updatedBy;

  public Short getId() {
    return id;
  }

  public void setId(Short id) {
    this.id = id;
  }

  public Long getTitipanNasabahCoaId() {
    return titipanNasabahCoaId;
  }

  public void setTitipanNasabahCoaId(Long titipanNasabahCoaId) {
    this.titipanNasabahCoaId = titipanNasabahCoaId;
  }

  public Long getNonTunaiTabunganCoaId() {
    return nonTunaiTabunganCoaId;
  }

  public void setNonTunaiTabunganCoaId(Long nonTunaiTabunganCoaId) {
    this.nonTunaiTabunganCoaId = nonTunaiTabunganCoaId;
  }

  public Long getNonTunaiGiroCoaId() {
    return nonTunaiGiroCoaId;
  }

  public void setNonTunaiGiroCoaId(Long nonTunaiGiroCoaId) {
    this.nonTunaiGiroCoaId = nonTunaiGiroCoaId;
  }

  public Long getNonTunaiDepositoCoaId() {
    return nonTunaiDepositoCoaId;
  }

  public void setNonTunaiDepositoCoaId(Long nonTunaiDepositoCoaId) {
    this.nonTunaiDepositoCoaId = nonTunaiDepositoCoaId;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public Long getUpdatedBy() {
    return updatedBy;
  }

  public void setUpdatedBy(Long updatedBy) {
    this.updatedBy = updatedBy;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }

  public boolean isTitipanLengkap() {
    return titipanNasabahCoaId != null;
  }

  public boolean isNonTunaiLengkap() {
    return MasterTransaksiMappingCodes.isNonTunaiLengkap(
        nonTunaiTabunganCoaId, nonTunaiGiroCoaId, nonTunaiDepositoCoaId);
  }
}
