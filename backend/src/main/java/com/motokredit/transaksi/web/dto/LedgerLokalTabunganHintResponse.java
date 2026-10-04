package com.motokredit.transaksi.web.dto;

import java.math.BigDecimal;

/**
 * Hint UI Ledger Lokal untuk leaf Tabungan (buka/tutup Rincian ABA).
 *
 * <p>FE-compat shape — prefer {@link LedgerLokalDemandHintResponse} / {@code /demand-hint}
 * (shared by Tabungan & Giro).
 */
public record LedgerLokalTabunganHintResponse(
    Long coaId, boolean leafUnderTabungan, boolean hasAktif, BigDecimal saldo) {}
