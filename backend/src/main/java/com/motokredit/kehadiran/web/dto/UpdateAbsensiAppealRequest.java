package com.motokredit.kehadiran.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateAbsensiAppealRequest(
    @NotBlank @Size(max = 2000) String appealText) {}
