package com.motokredit.collector.web.dto;

import java.time.Instant;

public record LaporanCollectorListItem(
    String cif,
    String nama,
    int telepon,
    int kunjungan,
    int sp,
    String lastJenis,
    String lastKeterangan,
    Instant lastSubmittedAt,
    String lastSubmitter,
    /** Gabungan cabang kontrak — diisi terutama mode filter 000. */
    String listCabang) {}
