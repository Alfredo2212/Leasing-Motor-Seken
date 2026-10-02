package com.motokredit.auth.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Self-service profile fields. Admin-only fields (username, SA, menus, hak,
 * limits, accountStatus, roleLabel, access window) are intentionally omitted.
 */
public record UpdateOwnProfileRequest(
    @NotBlank(message = "Nama lengkap wajib diisi")
    @Size(max = 128, message = "Nama lengkap maksimal 128 karakter")
    String fullName,

    @Size(max = 32, message = "NIK maksimal 32 karakter")
    String nik,

    @Size(max = 128, message = "Email maksimal 128 karakter")
    String email,

    @Size(max = 32, message = "No. HP maksimal 32 karakter")
    String phone,

    @Size(max = 128, message = "Jabatan maksimal 128 karakter")
    String jabatan,

    @Size(max = 128, message = "Departemen maksimal 128 karakter")
    String departemen
) {
}
