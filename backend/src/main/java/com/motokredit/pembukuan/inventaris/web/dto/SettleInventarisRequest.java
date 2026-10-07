package com.motokredit.pembukuan.inventaris.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Penyelesaian inventaris AKTIF — tanpa otorisasi. Tanggal = tanggal sistem bisnis.
 */
public record SettleInventarisRequest(
    @NotBlank(message = "Nomor inventaris wajib diisi") String nomorInventaris,
    @NotBlank(message = "Jenis inventaris wajib dipilih") String jenis,
    @NotBlank(message = "Keterangan penyelesaian wajib diisi")
        @Size(max = 1000, message = "Keterangan penyelesaian maksimal 1000 karakter")
        String keteranganPenyelesaian) {}
