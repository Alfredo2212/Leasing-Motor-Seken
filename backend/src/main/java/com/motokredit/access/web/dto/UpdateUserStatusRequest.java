package com.motokredit.access.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateUserStatusRequest(
    @NotBlank(message = "Status wajib diisi")
    @Pattern(regexp = "ACTIVE|INACTIVE|LOCKED", message = "Status harus ACTIVE, INACTIVE, atau LOCKED")
    String accountStatus
) {
}
