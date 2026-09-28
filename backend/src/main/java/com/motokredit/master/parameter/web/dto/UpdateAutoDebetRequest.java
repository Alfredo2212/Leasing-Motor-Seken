package com.motokredit.master.parameter.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record UpdateAutoDebetRequest(
    @NotNull(message = "Thresh denda wajib diisi")
    @DecimalMin(value = "0", message = "Thresh denda tidak boleh negatif")
    BigDecimal threshDendaPct,

    @NotBlank(message = "Mode denda wajib diisi")
    String modeDenda
) {
}
