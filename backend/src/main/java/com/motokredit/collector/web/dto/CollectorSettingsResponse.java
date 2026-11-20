package com.motokredit.collector.web.dto;

import java.time.Instant;

public record CollectorSettingsResponse(
    int poolX,
    CollectorKolFlagsDto poolKol,
    boolean setoranOn,
    int setoranX,
    CollectorKolFlagsDto setoranKol,
    boolean nplOn,
    int nplXmin,
    int nplW,
    Instant updatedAt) {}
