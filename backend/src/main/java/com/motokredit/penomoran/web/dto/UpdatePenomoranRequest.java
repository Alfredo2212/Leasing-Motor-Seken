package com.motokredit.penomoran.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdatePenomoranRequest(
    @NotBlank(message = "Kode tengah kontrak wajib diisi")
    @Size(max = 32, message = "Kode tengah maksimal 32 karakter")
    String kodeTengahKontrak,

    @NotBlank(message = "Prefix rekening wajib diisi")
    @Size(max = 32, message = "Prefix rekening maksimal 32 karakter")
    String prefixRekening
) {
}
