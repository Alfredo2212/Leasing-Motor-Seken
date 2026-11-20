package com.motokredit.master.pembukuan.web.dto;

import java.time.Instant;

public record MasterPembukuanPersediaanResponse(
    Long kendaraanCoaId,
    String kendaraanCoaLabel,
    Long lainnyaCoaId,
    String lainnyaCoaLabel,
    boolean kendaraanLengkap,
    boolean lainnyaLengkap,
    Instant updatedAt) {}
