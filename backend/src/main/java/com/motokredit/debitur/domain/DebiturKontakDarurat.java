package com.motokredit.debitur.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "debitur_kontak_darurat")
public class DebiturKontakDarurat {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "debitur_id", nullable = false)
  private Debitur debitur;

  @Column(nullable = false, length = 255)
  private String nama;

  @Column(length = 64)
  private String hubungan;

  @Column(name = "nomor_hp", length = 32)
  private String nomorHp;

  @Column(nullable = false)
  private short urutan = 1;

  public Long getId() {
    return id;
  }

  public Debitur getDebitur() {
    return debitur;
  }

  public void setDebitur(Debitur debitur) {
    this.debitur = debitur;
  }

  public String getNama() {
    return nama;
  }

  public void setNama(String nama) {
    this.nama = nama;
  }

  public String getHubungan() {
    return hubungan;
  }

  public void setHubungan(String hubungan) {
    this.hubungan = hubungan;
  }

  public String getNomorHp() {
    return nomorHp;
  }

  public void setNomorHp(String nomorHp) {
    this.nomorHp = nomorHp;
  }

  public short getUrutan() {
    return urutan;
  }

  public void setUrutan(short urutan) {
    this.urutan = urutan;
  }
}
