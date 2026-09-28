package com.motokredit.master.kredit.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** Singleton mapping PPKA 3 leaf — blueprint §12.15 G / tabel master_kredit_ppka_coa. */
@Entity
@Table(name = "master_kredit_ppka_coa")
public class MasterKreditPpkaCoa {

  public static final short SINGLETON_ID = 1;

  @Id
  private Short id = SINGLETON_ID;

  @Column(name = "coa_aset_pencadangan_id")
  private Long coaAsetPencadanganId;

  @Column(name = "coa_beban_pencadangan_id")
  private Long coaBebanPencadanganId;

  @Column(name = "coa_pendapatan_pemulihan_id")
  private Long coaPendapatanPemulihanId;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Short getId() {
    return id;
  }

  public void setId(Short id) {
    this.id = id;
  }

  public Long getCoaAsetPencadanganId() {
    return coaAsetPencadanganId;
  }

  public void setCoaAsetPencadanganId(Long coaAsetPencadanganId) {
    this.coaAsetPencadanganId = coaAsetPencadanganId;
  }

  public Long getCoaBebanPencadanganId() {
    return coaBebanPencadanganId;
  }

  public void setCoaBebanPencadanganId(Long coaBebanPencadanganId) {
    this.coaBebanPencadanganId = coaBebanPencadanganId;
  }

  public Long getCoaPendapatanPemulihanId() {
    return coaPendapatanPemulihanId;
  }

  public void setCoaPendapatanPemulihanId(Long coaPendapatanPemulihanId) {
    this.coaPendapatanPemulihanId = coaPendapatanPemulihanId;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }

  public boolean isComplete() {
    return coaAsetPencadanganId != null
        && coaBebanPencadanganId != null
        && coaPendapatanPemulihanId != null;
  }
}
