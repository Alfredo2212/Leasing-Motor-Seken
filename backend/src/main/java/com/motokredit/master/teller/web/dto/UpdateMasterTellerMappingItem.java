package com.motokredit.master.teller.web.dto;

public record UpdateMasterTellerMappingItem(
    String mappingCode, Long coaDebitId, Long coaCreditId) {}
