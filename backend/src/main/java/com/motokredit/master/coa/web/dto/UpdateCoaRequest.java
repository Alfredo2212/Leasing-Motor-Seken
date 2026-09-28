package com.motokredit.master.coa.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Update ringan Phase 1.4.4 — root hanya boleh ubah keterangan (bukan kode/nama). */
public record UpdateCoaRequest(
    @NotBlank(message = "Nama COA wajib diisi")
    @Size(max = 128, message = "Nama maksimal 128 karakter")
    String nama,

    @Size(max = 255, message = "Keterangan maksimal 255 karakter")
    String keterangan
) {
}
