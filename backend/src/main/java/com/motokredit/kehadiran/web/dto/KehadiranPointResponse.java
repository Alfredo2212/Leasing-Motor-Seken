package com.motokredit.kehadiran.web.dto;

import java.time.Instant;
import java.time.LocalTime;

public record KehadiranPointResponse(
    String kodeCabang,
    LocalTime jamMasuk,
    LocalTime jamPulang,
    Double lat,
    Double lng,
    int radiusM,
    boolean aktif,
    boolean hasCoordinates,
    Instant updatedAt) {}
