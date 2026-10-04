package com.motokredit.pembukuan.rincianaba.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Edit penempatan Deposito AKTIF — jatuh tempo dihitung ulang di server. */
public record UpdateRincianAbaDepositoRequest(
    @NotBlank(message = "Nomor rekening wajib diisi")
        @Size(max = 64, message = "Nomor rekening maksimal 64 karakter")
        String nomorRekening,
    @NotNull(message = "Bunga wajib diisi")
        @DecimalMin(value = "0", message = "Bunga tidak boleh negatif")
        BigDecimal bungaPa,
    @NotNull(message = "Jangka waktu wajib diisi")
        @Min(value = 1, message = "Jangka waktu minimal 1 bulan")
        Integer jangkaWaktuBulan,
    @NotNull(message = "Tanggal buka wajib diisi") LocalDate tanggalBuka) {}
