package com.motokredit.master.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record ProdukBiayaItemRequest(
    @NotNull(message = "Jenis biaya wajib dipilih") Long jenisBiayaId,
    @NotNull(message = "Nominal default wajib diisi")
        @DecimalMin(value = "0", message = "Nominal default tidak boleh negatif")
        BigDecimal nominalDefault) {}
