package com.motokredit.master.teller.web.dto;

public record MasterTellerMappingItemResponse(
    String mappingCode,
    String label,
    Long coaDebitId,
    String coaDebitLabel,
    Long coaCreditId,
    String coaCreditLabel,
    boolean debitAllowsParent,
    boolean creditAllowsParent,
    boolean lengkap) {}
