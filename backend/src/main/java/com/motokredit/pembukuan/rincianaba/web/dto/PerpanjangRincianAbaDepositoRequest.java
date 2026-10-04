package com.motokredit.pembukuan.rincianaba.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** Perpanjangan Deposito — bunga hanya untuk riwayat; JTO baris utama yang di-update. */
public record PerpanjangRincianAbaDepositoRequest(
    @NotNull(message = "Bunga wajib diisi")
        @DecimalMin(value = "0", message = "Bunga tidak boleh negatif")
        BigDecimal bungaPa) {}
