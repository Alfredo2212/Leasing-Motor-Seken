package com.motokredit.loan.web.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record ActivationStubJournalItemResponse(
    Long id,
    String jenis,
    String keterangan,
    BigDecimal nominal,
    Long coaDebetId,
    Long coaKreditId,
    String metaJson,
    Instant createdAt) {}
