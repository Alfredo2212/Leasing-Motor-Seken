package com.motokredit.transaksi.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Satu baris Ledger Lokal (Debet atau Kredit).
 *
 * <p>Opsional Tabungan (Rincian ABA): {@code nomorRekening} + {@code bungaPa} untuk pembukaan
 * (Debet leaf Tabungan tanpa AKTIF); {@code penutupanRekening} untuk penutupan (Kredit = saldo).
 *
 * <p>Opsional Deposito (Rincian ABA): Debet leaf Deposito = penempatan ({@code nomorRekening},
 * {@code bungaPa}, {@code jangkaWaktuBulan}, {@code tanggalBuka}); Kredit leaf Deposito =
 * pencairan ({@code rincianAbaId} wajib; nominal harus sama dengan penempatan AKTIF).
 *
 * <p>Opsional jual tunai kendaraan: Kredit leaf di bawah induk Persediaan Kendaraan wajib
 * {@code persediaanId}. Nominal terkunci = harga buku. Di luar baris itu field dikosongkan.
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
    Boolean penutupanRekening,
    Integer jangkaWaktuBulan,
    LocalDate tanggalBuka,
    Long rincianAbaId,
    @Size(max = 3, message = "Kode cabang maksimal 3 karakter") String kodeCabang,
    Long persediaanId) {}
