package com.motokredit.transaksi.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Kas Kasanah: jenis PENERIMAAN | PENGEMBALIAN; pecahan + keterangan. Nominal =
 * Σ(qty × pecahan). Overlimit: assigneeUserId + jalur; MEJA wajib password.
 */
public record CreateTransaksiKasKasanahRequest(
    @NotBlank(message = "Jenis wajib diisi (PENERIMAAN atau PENGEMBALIAN)") String jenis,
    @NotEmpty(message = "Minimal satu pecahan dengan qty lebih dari 0.")
        @Valid
        List<CreateTransaksiKasKasanahDenominasiItemRequest> items,
    @NotBlank(message = "Keterangan wajib diisi")
        @Size(max = 1000, message = "Keterangan maksimal 1000 karakter")
        String keterangan,
    Long assigneeUserId,
    String jalur,
    String password) {}
