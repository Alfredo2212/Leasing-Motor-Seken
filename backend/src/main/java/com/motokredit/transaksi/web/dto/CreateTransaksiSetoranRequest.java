package com.motokredit.transaksi.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Setoran langsung ATAU overlimit (Section 4A.2).
 * Overlimit: isi {@code assigneeUserId} + {@code jalur} ({@code REMOTE}|{@code MEJA});
 * MEJA wajib {@code password} assignee.
 * NON_TUNAI: wajib {@code coaBankLeafId} (leaf turunan dari induk Non Tunai Master Transaksi).
 * TUNAI: biarkan {@code coaBankLeafId} kosong (Debet = Kas Teller).
 */
public record CreateTransaksiSetoranRequest(
    @NotBlank(message = "Nomor rekening kredit wajib diisi")
        @Size(max = 32, message = "Nomor rekening maksimal 32 karakter")
        String nomorRekeningKredit,
    @NotNull(message = "Nominal wajib diisi")
        @DecimalMin(value = "0.01", message = "Nominal harus lebih dari 0")
        BigDecimal nominal,
    @NotBlank(message = "Metode pembayaran wajib dipilih") String metode,
    @NotBlank(message = "Keterangan wajib diisi")
        @Size(max = 1000, message = "Keterangan maksimal 1000 karakter")
        String keterangan,
    Long coaBankLeafId,
    Long assigneeUserId,
    String jalur,
    String password) {}
