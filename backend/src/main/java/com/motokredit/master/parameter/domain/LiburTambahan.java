package com.motokredit.master.parameter.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "libur_tambahan")
public class LiburTambahan {

  @Id
  @Column(name = "tanggal")
  private LocalDate tanggal;

  public LiburTambahan() {
  }

  public LiburTambahan(LocalDate tanggal) {
    this.tanggal = tanggal;
  }

  public LocalDate getTanggal() {
    return tanggal;
  }

  public void setTanggal(LocalDate tanggal) {
    this.tanggal = tanggal;
  }
}
