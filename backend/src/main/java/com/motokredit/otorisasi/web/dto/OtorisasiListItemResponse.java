package com.motokredit.otorisasi.web.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record OtorisasiListItemResponse(
    Long id,
    String jenis,
    String status,
    String jalur,
    Long loanContractId,
    String noReferensiInternal,
    BigDecimal plafon,
    Long userPengajuId,
    String pengajuNama,
    Long assigneeUserId,
    String assigneeNama,
    String keterangan,
    Instant createdAt,
    Instant decidedAt,
    boolean viaEdge) {}
