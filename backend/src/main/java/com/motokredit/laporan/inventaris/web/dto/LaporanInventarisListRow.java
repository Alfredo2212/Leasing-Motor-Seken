package com.motokredit.laporan.inventaris.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Proyeksi JPQL Layer 1 — COA label + as-of status/progress di-resolve di service (batch). */
public record LaporanInventarisListRow(
    Long id,
    String nomorInventaris,
    String jenis,
    LocalDate tanggalSet,
    String keterangan,
    BigDecimal nominal,
    int jangkaWaktuBulan,
    String amorMulai,
    String status,
    LocalDate tanggalPenyelesaian,
    Long coaPair1DebetId,
    Long coaPair1KreditId,
    Long coaPair2DebetId,
    Long coaPair2KreditId,
    Long userId,
    String userUsername,
    String userNama,
    /** Home cabang user pembuat dokumen (§17.3). */
    String creatorHomeBranch,
    Long otorisasiRequestId) {}
