package com.motokredit.master.kredit.web.dto;

public record UpsertMasterKreditJenisBiayaRequest(
    String nama,
    Long pair1CoaDebitId,
    Long pair1CoaCreditId,
    Long pair2CoaDebitId,
    Long pair2CoaCreditId) {}
