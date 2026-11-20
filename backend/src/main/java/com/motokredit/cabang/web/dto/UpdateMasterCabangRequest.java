package com.motokredit.cabang.web.dto;

import jakarta.validation.constraints.Size;

/** Nama dan/atau status aktif. Field null = tidak diubah. */
public record UpdateMasterCabangRequest(
    @Size(max = 128, message = "Nama cabang maksimal 128 karakter") String nama,
    Boolean aktif) {}
