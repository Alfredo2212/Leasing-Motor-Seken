package com.motokredit.auth.web.dto;

import java.time.Instant;
import java.time.LocalDate;

public record CalendarNoteItemResponse(LocalDate date, String content, Instant updatedAt) {
}
