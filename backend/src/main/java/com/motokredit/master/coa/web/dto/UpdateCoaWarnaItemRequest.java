package com.motokredit.master.coa.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record UpdateCoaWarnaItemRequest(
    @NotBlank String rootKode,
    @NotNull Short level,
    @NotBlank @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "colorHex harus format #RRGGBB")
        String colorHex) {}
