package com.motokredit.transaksi.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Satu baris Ledger Lokal (Debet atau Kredit).
 *
 * <p>Opsional Tabungan (Rincian ABA): {@code nomorRekening} + {@code bungaPa} untuk pembukaan
 * (Debet leaf Tabungan tanpa AKTIF); {@code penutupanRekening} untuk penutupan (Kredit = saldo).
 */
public record LedgerLokalLineRequest(
    @NotBlank(message = "Sisi baris wajib diisi (D atau C)")
        @Pattern(regexp = "[DC]", message = "Sisi baris harus D (Debet) atau C (Kredit)")
        String side,
    @NotNull(message = "COA wajib dipilih") Long coaId,
    @NotNull(message = "Nominal baris wajib diisi")
        @DecimalMin(value = "0.01", message = "Nominal baris harus lebih dari 0")
        BigDecimal nominal,
    @NotBlank(message = "Keterangan baris wajib diisi")
        @Size(max = 1000, message = "Keterangan baris maksimal 1000 karakter")
        String keterangan,
    @Size(max = 64, message = "Nomor rekening maksimal 64 karakter") String nomorRekening,
    @DecimalMin(value = "0.0", inclusive = true, message = "Bunga tidak boleh negatif")
        BigDecimal bungaPa,
    Boolean penutupanRekening) {}
