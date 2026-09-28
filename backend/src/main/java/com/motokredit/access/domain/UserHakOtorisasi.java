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
    uniqueConstraints = @UniqueConstraint(
        name = "uq_user_hak_user_jenis",
        columnNames = {"user_id", "jenis_otorisasi"}))
public class UserHakOtorisasi {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "jenis_otorisasi", nullable = false, length = 64)
  private String jenisOtorisasi;

  protected UserHakOtorisasi() {
  }

  public UserHakOtorisasi(Long userId, String jenisOtorisasi) {
    this.userId = userId;
    this.jenisOtorisasi = jenisOtorisasi;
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
}
