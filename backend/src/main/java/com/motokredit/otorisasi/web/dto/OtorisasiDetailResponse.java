package com.motokredit.otorisasi.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Detail Pending / Inbox / Outbox — data ringkas + histori + hak aksi viewer. */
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
    boolean viaEdge,
    List<OtorisasiSnapshotItemResponse> snapshots,
    /** Viewer saat ini adalah assignee (tukang otor). */
    boolean viewerIsAssignee,
    /** Viewer saat ini adalah pengaju. */
    boolean viewerIsPengaju,
    /** Boleh Setuju / Tolak / Revisi. */
    boolean canPutus,
    /** Boleh Cabut permintaan (pengaju + MENUNGGU). */
    boolean canCabut,
    /** Langkah timeline generik. */
    List<OtorisasiTimelineStepResponse> timeline,
    /**
     * Blok jurnal: PREVIEW (MENUNGGU dry-run), ACTUAL (Phase 2), atau NONE. Soft-fail di dalam
     * blok — detail HTTP tetap 200.
     */
    OtorisasiJurnalBlockResponse jurnal) {}
