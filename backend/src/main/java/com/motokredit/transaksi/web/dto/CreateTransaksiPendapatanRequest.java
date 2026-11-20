package com.motokredit.transaksi.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Pendapatan: sumber = norek XOR bank XOR kosong (Tunai); penempatan = leaf COA.
 * Overlimit: assigneeUserId + jalur; MEJA wajib password.
 */
public record CreateTransaksiPendapatanRequest(
    @Size(max = 32, message = "Nomor rekening maksimal 32 karakter") String nomorRekeningKredit,
    Long coaBankLeafId,
    @NotNull(message = "COA penempatan dana wajib dipilih") Long coaPenempatanId,
    /** Tag cabang sisi pendapatan (dropdown). Kosong → default home poster (PHASE 13.4). */
    @Size(max = 3, message = "Kode cabang maksimal 3 karakter") String kodeCabang,
    @NotNull(message = "Nominal wajib diisi")
        @DecimalMin(value = "0.01", message = "Nominal harus lebih dari 0")
        BigDecimal nominal,
    @NotBlank(message = "Keterangan wajib diisi")
        @Size(max = 1000, message = "Keterangan maksimal 1000 karakter")
        String keterangan,
    Long assigneeUserId,
    String jalur,
    String password) {}
