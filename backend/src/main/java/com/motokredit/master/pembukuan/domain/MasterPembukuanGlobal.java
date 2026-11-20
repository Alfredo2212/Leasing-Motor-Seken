package com.motokredit.master.pembukuan.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "master_pembukuan_globals")
public class MasterPembukuanGlobal {

  public static final short SINGLETON_ID = 1;

  @Id
  @Column(name = "id")
  private Short id = SINGLETON_ID;

  @Column(name = "inventaris_berwujud_coa_id")
  private Long inventarisBerwujudCoaId;

  @Column(name = "inventaris_tidak_berwujud_coa_id")
  private Long inventarisTidakBerwujudCoaId;

  @Column(name = "bdd_coa_id")
  private Long bddCoaId;

  @Column(name = "persediaan_kendaraan_coa_id")
  private Long persediaanKendaraanCoaId;

  @Column(name = "persediaan_lainnya_coa_id")
  private Long persediaanLainnyaCoaId;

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

  public Long getInventarisBerwujudCoaId() {
    return inventarisBerwujudCoaId;
  }

  public void setInventarisBerwujudCoaId(Long inventarisBerwujudCoaId) {
    this.inventarisBerwujudCoaId = inventarisBerwujudCoaId;
  }

  public Long getInventarisTidakBerwujudCoaId() {
    return inventarisTidakBerwujudCoaId;
  }

  public void setInventarisTidakBerwujudCoaId(Long inventarisTidakBerwujudCoaId) {
    this.inventarisTidakBerwujudCoaId = inventarisTidakBerwujudCoaId;
  }

  public Long getBddCoaId() {
    return bddCoaId;
  }

  public void setBddCoaId(Long bddCoaId) {
    this.bddCoaId = bddCoaId;
  }

  public Long getPersediaanKendaraanCoaId() {
    return persediaanKendaraanCoaId;
  }

  public void setPersediaanKendaraanCoaId(Long persediaanKendaraanCoaId) {
    this.persediaanKendaraanCoaId = persediaanKendaraanCoaId;
  }

  public Long getPersediaanLainnyaCoaId() {
    return persediaanLainnyaCoaId;
  }

  public void setPersediaanLainnyaCoaId(Long persediaanLainnyaCoaId) {
    this.persediaanLainnyaCoaId = persediaanLainnyaCoaId;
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

  public boolean isInventarisBerwujudLengkap() {
    return inventarisBerwujudCoaId != null;
  }

  public boolean isInventarisTidakBerwujudLengkap() {
    return inventarisTidakBerwujudCoaId != null;
  }

  public boolean isBddLengkap() {
    return bddCoaId != null;
  }

  public boolean isPersediaanKendaraanLengkap() {
    return persediaanKendaraanCoaId != null;
  }

  public boolean isPersediaanLainnyaLengkap() {
    return persediaanLainnyaCoaId != null;
  }
}
