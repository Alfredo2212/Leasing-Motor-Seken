package com.motokredit.auth.web.dto;

import java.time.Instant;

public record ChatMessageResponse(
    long id,
    long userId,
    String username,
    String displayName,
    String body,
    Instant createdAt
) {
}
