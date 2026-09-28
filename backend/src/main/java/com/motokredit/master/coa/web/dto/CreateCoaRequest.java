package com.motokredit.master.coa.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Create anak COA — level = parent.level + 1; kode opsional (auto-slot). */
public record CreateCoaRequest(
    @NotNull(message = "Parent COA wajib dipilih") Long parentId,
    /** Opsional — kosong = auto slot berikutnya di bawah parent. */
    @Size(max = 6, message = "Kode COA maksimal 6 digit") String kode,
    @NotBlank(message = "Nama COA wajib diisi")
        @Size(max = 128, message = "Nama maksimal 128 karakter")
        String nama,
    @Size(max = 255, message = "Keterangan maksimal 255 karakter") String keterangan,
    Boolean amortisasi) {}
