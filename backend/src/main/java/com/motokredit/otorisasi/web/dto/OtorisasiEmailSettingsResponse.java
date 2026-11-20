package com.motokredit.otorisasi.web.dto;

import java.time.Instant;

public record OtorisasiEmailSettingsResponse(
    boolean masterOn,
    boolean requestCore,
    boolean requestEdge,
    boolean statusCore,
    boolean statusEdge,
    boolean edgeEmailAvailable,
    Instant updatedAt) {}
