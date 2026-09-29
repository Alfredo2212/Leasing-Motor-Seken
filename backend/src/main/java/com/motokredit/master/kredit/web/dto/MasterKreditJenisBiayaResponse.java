package com.motokredit.master.kredit.web.dto;

import java.time.Instant;

public record MasterKreditJenisBiayaResponse(
    Long id,
    String nama,
    Long pair1CoaDebitId,
    String pair1CoaDebitLabel,
    Long pair1CoaCreditId,
    String pair1CoaCreditLabel,
    Long pair2CoaDebitId,
    String pair2CoaDebitLabel,
    Long pair2CoaCreditId,
    String pair2CoaCreditLabel,
    boolean modeAmor,
    boolean pair1Lengkap,
    boolean pair2Lengkap,
    boolean mappingLengkap,
    boolean usedFlag,
    boolean aktif,
    Instant updatedAt) {}
