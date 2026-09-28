package com.motokredit.otorisasi.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Detail Inbox/Outbox — data kredit ringkas + histori snapshot. */
public record OtorisasiDetailResponse(
    Long id,
    String jenis,
    String status,
    String jalur,
    Long loanContractId,
    String noReferensiInternal,
    Long debtorId,
    String debtorNama,
    BigDecimal plafon,
    Integer tenorBulan,
    BigDecimal sukuBungaFlat,
    String loanStatus,
    String lastOtorKeterangan,
    String snapshotRingkas,
    Long userPengajuId,
    String pengajuNama,
    Long assigneeUserId,
    String assigneeNama,
    String keterangan,
    Instant createdAt,
    Instant decidedAt,
    List<OtorisasiSnapshotItemResponse> snapshots) {}
