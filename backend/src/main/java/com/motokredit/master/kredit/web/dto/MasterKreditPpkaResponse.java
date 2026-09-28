package com.motokredit.master.kredit.web.dto;

import java.time.Instant;

public record MasterKreditPpkaResponse(
    Long coaAsetPencadanganId,
    String coaAsetPencadanganLabel,
    Long coaBebanPencadanganId,
    String coaBebanPencadanganLabel,
    Long coaPendapatanPemulihanId,
    String coaPendapatanPemulihanLabel,
    boolean lengkap,
    Instant updatedAt) {}
