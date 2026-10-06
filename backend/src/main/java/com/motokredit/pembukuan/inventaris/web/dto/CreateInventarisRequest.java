package com.motokredit.pembukuan.inventaris.web.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Create Inventaris. Overlimit: assigneeUserId + jalur; MEJA wajib password.
 */
public record CreateInventarisRequest(
    @NotBlank(message = "Jenis inventaris wajib dipilih") String jenis,
    @NotBlank(message = "Keterangan wajib diisi")
        @Size(max = 1000, message = "Keterangan maksimal 1000 karakter")
        String keterangan,
    @NotNull(message = "Nominal wajib diisi")
        @DecimalMin(value = "1", message = "Nominal harus lebih dari 0")
        BigDecimal nominal,
    @NotNull(message = "Jangka waktu wajib diisi")
        @Min(value = 1, message = "Jangka waktu minimal 1 bulan")
        @Max(value = 600, message = "Jangka waktu maksimal 600 bulan")
        Integer jangkaWaktuBulan,
    @NotBlank(message = "Amor mulai wajib dipilih") String amorMulai,
    @NotNull(message = "COA Pair 1 Debet wajib dipilih") Long coaPair1DebetId,
    @NotNull(message = "COA Pair 1 Kredit wajib dipilih") Long coaPair1KreditId,
    @NotNull(message = "COA Pair 2 Debet wajib dipilih") Long coaPair2DebetId,
    @NotNull(message = "COA Pair 2 Kredit wajib dipilih") Long coaPair2KreditId,
    Long assigneeUserId,
    String jalur,
    String password) {}
