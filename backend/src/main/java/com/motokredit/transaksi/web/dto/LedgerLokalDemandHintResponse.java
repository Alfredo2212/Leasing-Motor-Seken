package com.motokredit.transaksi.web.dto;

import java.math.BigDecimal;

/**
 * Hint UI Ledger Lokal untuk leaf demand-deposit. shared by Tabungan & Giro.
 *
 * <p>{@code jenis} = TABUNGAN | GIRO | null (bukan leaf di bawah induk demand).
 */
public record LedgerLokalDemandHintResponse(
    Long coaId, String jenis, boolean leafUnderDemand, boolean hasAktif, BigDecimal saldo) {}
