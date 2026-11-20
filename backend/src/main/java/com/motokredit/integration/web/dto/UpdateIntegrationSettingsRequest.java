package com.motokredit.integration.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdateIntegrationSettingsRequest(
    @Size(max = 255) String smtpHost,
    @Min(1) @Max(65535) Integer smtpPort,
    @Size(max = 255) String smtpUsername,
    @Size(max = 512) String smtpPassword,
    Boolean clearSmtpPassword,
    @Size(max = 255) String smtpFromEmail,
    @Size(max = 128) String smtpFromName,
    Boolean smtpUseTls,
    @Size(max = 512) String googleApiKey,
    Boolean clearGoogleApiKey) {}
