package com.motokredit.license.web.dto;

import jakarta.validation.constraints.NotBlank;

public record UnlockLicenseRequest(
    @NotBlank(message = "Token lisensi wajib diisi") String token
) {}
