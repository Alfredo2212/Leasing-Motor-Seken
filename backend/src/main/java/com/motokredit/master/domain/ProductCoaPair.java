package com.motokredit.master.domain;

/** Pasangan COA Dr/Cr untuk jurnal (produk / pelunasan). */
public record ProductCoaPair(Long coaDebitId, Long coaCreditId) {

  public boolean isComplete() {
    return coaDebitId != null && coaCreditId != null;
  }

  /** Reverse arah (drop ↔ bayar untuk pokok). */
  public ProductCoaPair reverse() {
    return new ProductCoaPair(coaCreditId, coaDebitId);
  }
}
