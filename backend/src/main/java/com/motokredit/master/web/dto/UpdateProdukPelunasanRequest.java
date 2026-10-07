package com.motokredit.master.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record UpdateProdukPelunasanRequest(
    @NotBlank(message = "Mode bunga wajib diisi") String modeBungaPelunasan,
    @NotBlank(message = "Mode penalty wajib diisi") String modePenaltyPelunasan,
    @NotNull(message = "Penalty % wajib diisi")
        @DecimalMin(value = "0", message = "Penalty % tidak boleh negatif")
        BigDecimal penaltyPctDefault,
    Long penaltyCoaDebitId,
    Long penaltyCoaCreditId) {}
