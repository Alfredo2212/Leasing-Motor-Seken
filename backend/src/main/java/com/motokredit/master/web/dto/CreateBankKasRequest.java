package com.motokredit.master.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateBankKasRequest(
    @NotBlank(message = "Kode bank/kas wajib diisi")
    @Size(max = 32, message = "Kode bank/kas maksimal 32 karakter")
    String kode,

    @NotBlank(message = "Nama bank/kas wajib diisi")
    @Size(max = 128, message = "Nama bank/kas maksimal 128 karakter")
    String nama,

    @NotBlank(message = "Tipe wajib diisi")
    String tipe,

    @NotNull(message = "Status aktif wajib diisi")
    Boolean aktif,

    @Size(max = 255, message = "Keterangan maksimal 255 karakter")
    String keterangan
) {
}
