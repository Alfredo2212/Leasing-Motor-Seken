package com.motokredit.collection.web.dto;

import java.math.BigDecimal;

/**
 * Baris list Collection Kolek — satu baris per kontrak (blueprint §5.9). KOL = {@code
 * kol_saat_ini}; hari tunggak = MAX antar baris jadwal.
 */
public record KolekListItemResponse(
    Long loanContractId,
    String nomorRekeningKredit,
    String nomorKontrak,
    String debtorNama,
    Short kolSaatIni,
    Integer maxHariTunggak,
    BigDecimal sisaPokok,
    BigDecimal sisaBunga,
    BigDecimal denda,
    BigDecimal saldoBerjalan) {}
