package com.motokredit.otorisasi.web.dto;

import java.time.Instant;

public record OtorisasiRequestResponse(
    Long id,
    String jenis,
    String status,
    String jalur,
    Long loanContractId,
    Long userPengajuId,
    Long assigneeUserId,
    String keterangan,
    Instant createdAt,
    Instant decidedAt,
    boolean viaEdge) {}
