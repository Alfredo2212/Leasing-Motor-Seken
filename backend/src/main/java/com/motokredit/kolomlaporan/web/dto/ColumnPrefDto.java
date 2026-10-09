package com.motokredit.kolomlaporan.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ColumnPrefDto(
    @NotBlank String key, @NotNull Boolean visible, @NotNull Integer order) {}
