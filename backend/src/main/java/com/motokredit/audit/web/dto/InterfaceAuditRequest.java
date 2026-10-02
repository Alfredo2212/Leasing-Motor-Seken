package com.motokredit.audit.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InterfaceAuditRequest(
    @NotBlank(message = "Action wajib diisi")
    @Size(max = 64, message = "Action maksimal 64 karakter")
    String action,

    @NotBlank(message = "Page wajib diisi")
    @Size(max = 256, message = "Page maksimal 256 karakter")
    String page,

    @Size(max = 500, message = "Detail maksimal 500 karakter")
    String detail
) {}
