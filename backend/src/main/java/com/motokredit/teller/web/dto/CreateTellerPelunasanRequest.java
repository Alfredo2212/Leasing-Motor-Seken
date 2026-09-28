package com.motokredit.teller.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record CreateTellerPelunasanRequest(
    @NotBlank(message = "Nomor rekening kredit wajib diisi") String nomorRekeningKredit,
    @NotNull(message = "Penalty % wajib diisi")
        @DecimalMin(value = "0", message = "Penalty % tidak boleh negatif")
        BigDecimal penaltyPct,
    Long assigneeUserId,
    String jalur,
    String password) {}
