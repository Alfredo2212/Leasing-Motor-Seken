package com.motokredit.master.parameter.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record KolekRowDto(
    @Min(value = 1, message = "Nomor KOL harus 1–5")
    @Max(value = 5, message = "Nomor KOL harus 1–5")
    short kol,

    @NotNull(message = "Hari min wajib diisi")
    @Min(value = 0, message = "Hari min tidak boleh negatif")
    Integer hariMin,

    Integer hariMax,

    BigDecimal ppkaPct,

    @NotBlank(message = "Urutan pemotongan wajib diisi")
    String urutanPemotongan
) {
}
