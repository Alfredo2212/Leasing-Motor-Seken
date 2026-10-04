package com.motokredit.pembukuan.rincianaba.web.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Leaf response for demand-deposit Rincian ABA. shared by Tabungan & Giro (identical shape).
 */
public record RincianAbaTabunganLeafResponse(
    Long coaId,
    String coaKode,
    String coaNama,
    BigDecimal coaSaldo,
    /** null jika belum ada baris AKTIF; true/false jika ada (nominal AKTIF vs saldo COA). */
    Boolean balance,
    List<RincianAbaRowResponse> rows) {}
