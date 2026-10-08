package com.motokredit.branding.web.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateBrandingRequest(
    @Size(max = 100, message = "Nama sistem maksimal 100 karakter")
    String namaSistem,

    @Size(max = 100, message = "Nama PDF maksimal 100 karakter")
    String namaPdf,

    @Size(max = 80, message = "Tagline maksimal 80 karakter")
    String tagline,

    @Size(max = 7, message = "Warna primer tidak valid")
    @Pattern(
        regexp = "^$|^#[0-9A-Fa-f]{6}$",
        message = "Warna primer harus format #RRGGBB")
    String colorPrimary,

    @Size(max = 7, message = "Warna sidebar tidak valid")
    @Pattern(
        regexp = "^$|^#[0-9A-Fa-f]{6}$",
        message = "Warna sidebar harus format #RRGGBB")
    String colorSidebar,

    @Size(max = 300, message = "Alamat maksimal 300 karakter")
    String alamat,

    @Size(max = 100, message = "Telepon maksimal 100 karakter")
    String telepon,

    @Size(max = 100, message = "Email perusahaan maksimal 100 karakter")
    String emailPerusahaan,

    @Size(max = 100, message = "Email IT maksimal 100 karakter")
    String emailIt,

    Boolean kopSuratAktif
) {
}
