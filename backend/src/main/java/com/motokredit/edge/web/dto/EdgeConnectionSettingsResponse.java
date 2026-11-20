package com.motokredit.edge.web.dto;

import java.time.Instant;

public record EdgeConnectionSettingsResponse(
    String baseUrl,
    boolean hasApiKey,
    int intervalMinutes,
    Instant lastRunAt,
    String lastStatus,
    String lastMessage,
    Instant updatedAt) {}
