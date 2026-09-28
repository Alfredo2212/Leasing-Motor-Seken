package com.motokredit.master.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdatePusatRequest(
    @NotBlank(message = "Nama pusat wajib diisi")
    @Size(max = 128, message = "Nama pusat maksimal 128 karakter")
    String nama,

    @NotNull(message = "Status aktif wajib diisi")
    Boolean aktif
) {
}
