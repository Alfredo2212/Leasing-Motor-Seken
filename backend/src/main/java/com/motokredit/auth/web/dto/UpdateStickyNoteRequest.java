package com.motokredit.auth.web.dto;

import jakarta.validation.constraints.Size;

public record UpdateStickyNoteRequest(
    @Size(max = 20000, message = "Catatan tempel maksimal 20000 karakter")
    String content
) {
}
