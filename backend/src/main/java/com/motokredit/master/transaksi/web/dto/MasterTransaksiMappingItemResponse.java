package com.motokredit.master.transaksi.web.dto;

public record MasterTransaksiMappingItemResponse(
    String mappingCode,
    String label,
    Long coaDebitId,
    String coaDebitLabel,
    Long coaCreditId,
    String coaCreditLabel,
    boolean debitRequired,
    boolean creditRequired,
    boolean debitAllowsParent,
    boolean creditAllowsParent,
    boolean debitUsesGlobalTitipan,
    boolean creditUsesGlobalTitipan,
    boolean lengkap) {}
