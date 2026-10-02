package com.motokredit.auth.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateSessionIdleRequest(
    @NotNull(message = "Waktu Session Autokick wajib diisi")
    @Min(value = 1, message = "Waktu Session Autokick harus lebih dari 0 menit")
    Integer sessionIdleMinutes
) {
}
