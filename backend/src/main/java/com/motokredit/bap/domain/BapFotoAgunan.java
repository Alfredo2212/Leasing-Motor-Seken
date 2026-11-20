package com.motokredit.bap.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Shell Foto Agunan. ID sama dengan Laporan BAP. Isi foto = Section 5. */
@Entity
@Table(name = "bap_foto_agunan")
public class BapFotoAgunan {

  @Id
  @Column(name = "bap_id")
  private Long bapId;

  public static final String MENTAH = "MENTAH";
  public static final String FINAL = "FINAL";
  public static final String FOLDER_MENTAH = "Mentah";

  @Column(nullable = false)
  private boolean aktif = true;

  @Column(nullable = false, length = 16)
  private String klasifikasi = MENTAH;

  @Column(name = "cek_ulang_upaya", nullable = false)
  private int cekUlangUpaya = 0;

  protected BapFotoAgunan() {}

  public BapFotoAgunan(Long bapId, boolean aktif) {
    this.bapId = bapId;
    this.aktif = aktif;
  }

  public Long getBapId() {
    return bapId;
  }

  public boolean isAktif() {
    return aktif;
  }

  public void setAktif(boolean aktif) {
    this.aktif = aktif;
  }

  public String getKlasifikasi() {
    return klasifikasi;
  }

  public void setKlasifikasi(String klasifikasi) {
    this.klasifikasi = klasifikasi;
  }

  public int getCekUlangUpaya() {
    return cekUlangUpaya;
  }

  public void setCekUlangUpaya(int cekUlangUpaya) {
    this.cekUlangUpaya = cekUlangUpaya;
  }
}
