package com.motokredit.transaksi.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Pemindahbukuan titipan antar rekening. Overlimit: assigneeUserId + jalur; MEJA wajib password.
 */
public record CreateTransaksiPemindahbukuanRequest(
    @NotBlank(message = "Nomor rekening sumber wajib diisi")
        @Size(max = 32, message = "Nomor rekening sumber maksimal 32 karakter")
        String nomorRekeningSumber,
    @NotBlank(message = "Nomor rekening tujuan wajib diisi")
        @Size(max = 32, message = "Nomor rekening tujuan maksimal 32 karakter")
        String nomorRekeningTujuan,
    @NotNull(message = "Nominal wajib diisi")
        @DecimalMin(value = "0.01", message = "Nominal harus lebih dari 0")
        BigDecimal nominal,
    @NotBlank(message = "Keterangan wajib diisi")
        @Size(max = 1000, message = "Keterangan maksimal 1000 karakter")
        String keterangan,
    Long assigneeUserId,
    String jalur,
    String password) {}
