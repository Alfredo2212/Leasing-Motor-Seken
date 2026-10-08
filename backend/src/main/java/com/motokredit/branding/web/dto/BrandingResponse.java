package com.motokredit.branding.web.dto;

import java.time.Instant;

public record BrandingResponse(
    String namaSistem,
    String namaPdf,
    String tagline,
    String colorPrimary,
    String colorSidebar,
    String alamat,
    String telepon,
    String emailPerusahaan,
    String emailIt,
    boolean kopSuratAktif,
    boolean hasLogo,
    boolean hasLoginBackground,
    String logoUrl,
    String loginBackgroundUrl,
    Instant updatedAt
) {
}
