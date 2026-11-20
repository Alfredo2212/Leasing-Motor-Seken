package com.motokredit.bap.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "bap_cetak_grup")
public class BapCetakGrup {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 160)
  private String nama;

  @Column(nullable = false, length = 120)
  private String kota;

  @Column(name = "disetujui_kiri_user_id", nullable = false)
  private Long disetujuiKiriUserId;

  @Column(name = "disetujui_kanan_user_id", nullable = false)
  private Long disetujuiKananUserId;

  protected BapCetakGrup() {}

  public BapCetakGrup(String nama, String kota, Long disetujuiKiriUserId, Long disetujuiKananUserId) {
    this.nama = nama;
    this.kota = kota;
    this.disetujuiKiriUserId = disetujuiKiriUserId;
    this.disetujuiKananUserId = disetujuiKananUserId;
  }

  public Long getId() {
    return id;
  }

  public String getNama() {
    return nama;
  }

  public void setNama(String nama) {
    this.nama = nama;
  }

  public String getKota() {
    return kota;
  }

  public void setKota(String kota) {
    this.kota = kota;
  }

  public Long getDisetujuiKiriUserId() {
    return disetujuiKiriUserId;
  }

  public void setDisetujuiKiriUserId(Long disetujuiKiriUserId) {
    this.disetujuiKiriUserId = disetujuiKiriUserId;
  }

  public Long getDisetujuiKananUserId() {
    return disetujuiKananUserId;
  }

  public void setDisetujuiKananUserId(Long disetujuiKananUserId) {
    this.disetujuiKananUserId = disetujuiKananUserId;
  }
}
