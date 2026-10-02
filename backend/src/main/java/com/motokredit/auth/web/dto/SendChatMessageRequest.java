package com.motokredit.auth.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendChatMessageRequest(
    @NotBlank(message = "Pesan tidak boleh kosong")
    @Size(max = 2000, message = "Pesan maksimal 2000 karakter")
    String body
) {
}
