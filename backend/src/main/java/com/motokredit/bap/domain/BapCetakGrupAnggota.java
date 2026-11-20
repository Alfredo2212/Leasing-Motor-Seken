package com.motokredit.bap.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "bap_cetak_grup_anggota",
    uniqueConstraints =
        @UniqueConstraint(name = "uq_bap_cetak_anggota_user", columnNames = "user_id"))
public class BapCetakGrupAnggota {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "grup_id", nullable = false)
  private Long grupId;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  protected BapCetakGrupAnggota() {}

  public BapCetakGrupAnggota(Long grupId, Long userId) {
    this.grupId = grupId;
    this.userId = userId;
  }

  public Long getId() {
    return id;
  }

  public Long getGrupId() {
    return grupId;
  }

  public Long getUserId() {
    return userId;
  }
}
