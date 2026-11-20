package com.motokredit.collector.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateCollectorSettingsRequest(
    @NotNull @Min(0) Integer poolX,
    @NotNull @Valid CollectorKolFlagsDto poolKol,
    @NotNull Boolean setoranOn,
    @NotNull @Min(0) Integer setoranX,
    @NotNull @Valid CollectorKolFlagsDto setoranKol,
    @NotNull Boolean nplOn,
    @NotNull @Min(0) Integer nplXmin,
    @NotNull @Min(0) Integer nplW) {}
