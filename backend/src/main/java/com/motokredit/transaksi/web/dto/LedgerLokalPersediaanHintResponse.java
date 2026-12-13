package com.motokredit.transaksi.web.dto;

import java.math.BigDecimal;
import java.util.List;

/** Hint UI Ledger Lokal untuk jual tunai satu unit Persediaan Kendaraan. */
public record LedgerLokalPersediaanHintResponse(
    Long coaId, boolean leafUnderPersediaanKendaraan, List<UnitOption> units) {

  /** Opsi pemilih unit AKTIF pada leaf Kredit persediaan kendaraan. */
  public record UnitOption(Long id, String ringkasan, BigDecimal harga, String kodeCabang) {}
}
