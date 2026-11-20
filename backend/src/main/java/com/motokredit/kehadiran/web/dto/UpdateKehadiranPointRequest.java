package com.motokredit.kehadiran.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalTime;

public record UpdateKehadiranPointRequest(
    @NotNull LocalTime jamMasuk,
    @NotNull LocalTime jamPulang,
    Double lat,
    Double lng,
    @NotNull @Min(10) @Max(5000) Integer radiusM,
    Boolean aktif) {}
