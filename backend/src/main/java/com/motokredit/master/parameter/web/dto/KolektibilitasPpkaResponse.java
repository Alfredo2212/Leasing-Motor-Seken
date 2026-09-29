package com.motokredit.master.parameter.web.dto;

import java.time.Instant;

public record KolektibilitasPpkaResponse(
    Long coaAsetPencadanganId,
    String coaAsetPencadanganLabel,
    Long coaBebanPencadanganId,
    String coaBebanPencadanganLabel,
    Long coaPendapatanPemulihanId,
    String coaPendapatanPemulihanLabel,
    boolean lengkap,
    Instant updatedAt) {}
