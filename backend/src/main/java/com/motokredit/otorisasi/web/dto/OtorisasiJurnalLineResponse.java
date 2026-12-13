package com.motokredit.otorisasi.web.dto;

import java.math.BigDecimal;

/** Satu baris jurnal di blok preview/aktual otorisasi. */
public record OtorisasiJurnalLineResponse(
    Long coaId,
    String coaKode,
    String coaNama,
    /** {@code D} atau {@code C}. */
    String side,
    BigDecimal debit,
    BigDecimal kredit,
    BigDecimal nominal,
    String keteranganSistem,
    String keteranganUser,
    String eventType,
    /** Pengelompokan pasangan (mis. pencairan / PPKA / Pair1). */
    String groupKey,
    /** Tag cabang baris. Null bila preview/aktual belum punya tag. */
    String kodeCabang) {}
