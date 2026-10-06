package com.motokredit.transaksi.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record CreateTransaksiPelunasanRequest(
    @NotBlank(message = "Nomor rekening kredit wajib diisi") String nomorRekeningKredit,
    @NotNull(message = "Penalty % wajib diisi")
        @DecimalMin(value = "0", message = "Penalty % tidak boleh negatif")
        BigDecimal penaltyPct,
    @NotNull(message = "Bunga wajib diisi")
        @DecimalMin(value = "0", message = "Bunga tidak boleh negatif")
        BigDecimal bungaComponent,
    Long assigneeUserId,
    String jalur,
    String password) {}
