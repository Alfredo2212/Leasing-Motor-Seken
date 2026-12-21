package com.motokredit.transaksi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Baris pecahan satu transaksi Kas Kasanah. Dipakai transaksi, reversal, dan expand laporan.
 * {@code pecahan} disimpan sebagai nilai rupiah agar histori tetap terbaca jika pecahan dihapus.
 */
@Entity
@Table(
    name = "transaksi_kas_kasanah_denominasi",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_transaksi_kas_kasanah_denominasi",
            columnNames = {"transaksi_id", "pecahan"}))
public class TransaksiKasKasanahDenominasi {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "transaksi_id", nullable = false)
  private Long transaksiId;

  @Column(nullable = false)
  private int pecahan;

  @Column(nullable = false)
  private int qty;

  public Long getId() {
    return id;
  }

  public Long getTransaksiId() {
    return transaksiId;
  }

  public void setTransaksiId(Long transaksiId) {
    this.transaksiId = transaksiId;
  }

  public int getPecahan() {
    return pecahan;
  }

  public void setPecahan(int pecahan) {
    this.pecahan = pecahan;
  }

  public int getQty() {
    return qty;
  }

  public void setQty(int qty) {
    this.qty = qty;
  }
}
