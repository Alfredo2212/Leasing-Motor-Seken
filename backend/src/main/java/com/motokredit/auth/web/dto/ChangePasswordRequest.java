package com.motokredit.auth.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
    @NotBlank(message = "Password lama wajib diisi")
    @Size(max = 100, message = "Password lama maksimal 100 karakter")
    String oldPassword,

    @NotBlank(message = "Password baru wajib diisi")
    @Size(max = 100, message = "Password baru maksimal 100 karakter")
    String newPassword
) {
}
