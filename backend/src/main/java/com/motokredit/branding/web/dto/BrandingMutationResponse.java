package com.motokredit.branding.web.dto;

public record BrandingMutationResponse(
    String message,
    BrandingResponse branding
) {
}
