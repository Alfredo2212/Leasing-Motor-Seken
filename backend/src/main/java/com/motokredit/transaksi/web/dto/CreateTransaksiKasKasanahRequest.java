package com.motokredit.transaksi.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Kas Kasanah: jenis PENERIMAAN | PENGEMBALIAN; hanya nominal + keterangan teller.
 * Overlimit: assigneeUserId + jalur; MEJA wajib password.
 */
public record CreateTransaksiKasKasanahRequest(
    @NotBlank(message = "Jenis wajib diisi (PENERIMAAN atau PENGEMBALIAN)") String jenis,
    @NotNull(message = "Nominal wajib diisi")
        @DecimalMin(value = "0.01", message = "Nominal harus lebih dari 0")
        BigDecimal nominal,
    @NotBlank(message = "Keterangan wajib diisi")
        @Size(max = 1000, message = "Keterangan maksimal 1000 karakter")
        String keterangan,
    Long assigneeUserId,
    String jalur,
    String password) {}
