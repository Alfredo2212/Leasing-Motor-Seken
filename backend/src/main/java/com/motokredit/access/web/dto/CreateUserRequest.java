package com.motokredit.access.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateUserRequest(
    @NotBlank(message = "Username wajib diisi")
    @Size(max = 64, message = "Username maksimal 64 karakter")
    String username,

    @NotBlank(message = "Password wajib diisi")
    @Size(min = 6, max = 100, message = "Password minimal 6 karakter")
    String password,

    @NotBlank(message = "Nama lengkap wajib diisi")
    @Size(max = 128, message = "Nama lengkap maksimal 128 karakter")
    String fullName,

    Boolean active,

    List<String> menuCodes
) {
}
