package com.motokredit.master.transaksi.web.dto;

public record UpdateMasterTransaksiMappingItem(
    String mappingCode, Long coaDebitId, Long coaCreditId) {}
