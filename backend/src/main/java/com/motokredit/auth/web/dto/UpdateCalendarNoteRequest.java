package com.motokredit.auth.web.dto;

import jakarta.validation.constraints.Size;

public record UpdateCalendarNoteRequest(
    @Size(max = 20000, message = "Catatan kalender maksimal 20000 karakter")
    String content
) {
}
