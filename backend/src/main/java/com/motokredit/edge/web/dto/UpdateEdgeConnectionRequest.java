package com.motokredit.edge.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdateEdgeConnectionRequest(
    @Size(max = 512) String baseUrl,
    @Size(max = 512) String apiKey,
    /** null = jangan ubah API key; string kosong = hapus. */
    Boolean clearApiKey,
    @Min(1) @Max(1440) Integer intervalMinutes) {}
