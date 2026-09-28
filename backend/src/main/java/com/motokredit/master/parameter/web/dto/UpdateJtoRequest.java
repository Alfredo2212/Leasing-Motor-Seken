package com.motokredit.master.parameter.web.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateJtoRequest(
    @NotBlank(message = "Mode JTO wajib diisi")
    String modeJto
) {
}
