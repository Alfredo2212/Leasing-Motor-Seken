package com.motokredit.access.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "user_laporan_scope",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_user_laporan_scope_user_cabang",
            columnNames = {"user_id", "kode_cabang"}))
public class UserLaporanScope {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "kode_cabang", nullable = false, length = 3)
  private String kodeCabang;

  protected UserLaporanScope() {}

  public UserLaporanScope(Long userId, String kodeCabang) {
    this.userId = userId;
    this.kodeCabang = kodeCabang;
  }

  public Long getId() {
    return id;
  }

  public Long getUserId() {
    return userId;
  }

  public String getKodeCabang() {
    return kodeCabang;
  }
}
