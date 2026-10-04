package com.motokredit.transaksi.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Hint UI Ledger Lokal untuk leaf Deposito (penempatan / pencairan). */
public record LedgerLokalDepositoHintResponse(
    Long coaId,
    boolean leafUnderDeposito,
    int aktifCount,
    BigDecimal saldo,
    List<AktifOption> aktif) {

  /** Opsi dropdown pencairan — Deposito AKTIF pada leaf. */
  public record AktifOption(
      Long id,
      String nomorRekening,
      BigDecimal nominal,
      BigDecimal bungaPa,
      Integer jangkaWaktuBulan,
      LocalDate tanggalBuka,
      LocalDate tanggalJatuhTempo) {}
}
