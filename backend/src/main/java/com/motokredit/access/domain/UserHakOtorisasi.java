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
    name = "user_hak_otorisasi",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_user_hak_user_jenis_cabang",
            columnNames = {"user_id", "jenis_otorisasi", "kode_cabang"}))
public class UserHakOtorisasi {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "jenis_otorisasi", nullable = false, length = 64)
  private String jenisOtorisasi;

  @Column(name = "kode_cabang", nullable = false, length = 3)
  private String kodeCabang;

  protected UserHakOtorisasi() {}

  public UserHakOtorisasi(Long userId, String jenisOtorisasi, String kodeCabang) {
    this.userId = userId;
    this.jenisOtorisasi = jenisOtorisasi;
    this.kodeCabang = kodeCabang;
  }

  public Long getId() {
    return id;
  }

  public Long getUserId() {
    return userId;
  }

  public String getJenisOtorisasi() {
    return jenisOtorisasi;
  }

  public String getKodeCabang() {
    return kodeCabang;
  }
}
