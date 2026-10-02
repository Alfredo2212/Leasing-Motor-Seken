package com.motokredit.auth.web.dto;

import java.time.Instant;

public record StickyNoteResponse(String content, Instant updatedAt) {
}
