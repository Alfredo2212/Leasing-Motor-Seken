package com.motokredit.transaksi.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Satu baris pecahan input transaksi Kas Kasanah. */
public record CreateTransaksiKasKasanahDenominasiItemRequest(
    @NotNull(message = "denominasiId wajib diisi") Long denominasiId,
    @NotNull(message = "Qty wajib diisi")
        @Min(value = 0, message = "Qty denominasi tidak boleh negatif")
        Integer qty) {}
