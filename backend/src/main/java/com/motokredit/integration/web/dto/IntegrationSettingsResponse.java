package com.motokredit.integration.web.dto;

import java.time.Instant;

public record IntegrationSettingsResponse(
    String smtpHost,
    Integer smtpPort,
    String smtpUsername,
    boolean hasSmtpPassword,
    String smtpFromEmail,
    String smtpFromName,
    boolean smtpUseTls,
    boolean hasGoogleApiKey,
    Instant updatedAt) {}
