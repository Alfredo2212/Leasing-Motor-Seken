package com.motokredit.pembukuan.rincianaba.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** Edit dari Rincian ABA — hanya bunga (% p.a.). Field lain diabaikan/tidak diterima. */
public record UpdateRincianAbaBungaRequest(
    @NotNull(message = "Bunga wajib diisi")
        @DecimalMin(value = "0", message = "Bunga tidak boleh negatif")
        BigDecimal bungaPa) {}
