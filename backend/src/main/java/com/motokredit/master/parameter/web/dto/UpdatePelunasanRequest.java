package com.motokredit.master.parameter.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record UpdatePelunasanRequest(
    @NotBlank(message = "Mode bunga wajib diisi")
    String modeBunga,

    @NotNull(message = "Penalty % default wajib diisi")
    @DecimalMin(value = "0", message = "Penalty % tidak boleh negatif")
    BigDecimal penaltyPctDefault
) {
}
