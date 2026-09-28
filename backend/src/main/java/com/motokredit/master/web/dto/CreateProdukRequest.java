package com.motokredit.master.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateProdukRequest(
    @NotBlank(message = "Kode produk wajib diisi")
    @Size(max = 32, message = "Kode produk maksimal 32 karakter")
    String kode,

    @NotBlank(message = "Nama produk wajib diisi")
    @Size(max = 128, message = "Nama produk maksimal 128 karakter")
    String nama,

    @NotNull(message = "Status aktif wajib diisi")
    Boolean aktif,

    @Size(max = 255, message = "Keterangan maksimal 255 karakter")
    String keterangan
) {
}
