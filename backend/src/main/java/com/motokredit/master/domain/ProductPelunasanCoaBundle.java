package com.motokredit.master.domain;

/**
 * Bundle COA produk untuk gate & jurnal pelunasan.
 * Pokok disimpan arah drop → bayar/pelunasan pakai {@link #pokokBayar()}.
 * Bunga/denda/penalty sudah arah pembayaran / pelunasan.
 */
public record ProductPelunasanCoaBundle(
    Product product,
    ProductCoaPair pokokDrop,
    ProductCoaPair bungaBayar,
    ProductCoaPair dendaBayar,
    ProductCoaPair penaltyPelunasan,
    String modeBunga,
    java.math.BigDecimal penaltyPctDefault) {

  public ProductCoaPair pokokBayar() {
    return pokokDrop.reverse();
  }
}
