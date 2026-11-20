package com.xentrix.edge.web.dto;

import java.time.Instant;

public record BapMutationResponse(
    String message, long id, String namaDebitur, Instant submittedAt) {}
