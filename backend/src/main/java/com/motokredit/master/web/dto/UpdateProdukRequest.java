package com.motokredit.master.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record UpdateProdukRequest(
    @NotBlank(message = "Kode produk wajib diisi")
        @Size(max = 32, message = "Kode produk maksimal 32 karakter")
        String kode,
    @NotBlank(message = "Nama produk wajib diisi")
        @Size(max = 128, message = "Nama produk maksimal 128 karakter")
        String nama,
    @NotNull(message = "Status aktif wajib diisi") Boolean aktif,
    @Size(max = 255, message = "Keterangan maksimal 255 karakter") String keterangan,
    Long pokokCoaDebitId,
    Long pokokCoaCreditId,
    Long bungaCoaDebitId,
    Long bungaCoaCreditId,
    Long dendaCoaDebitId,
    Long dendaCoaCreditId,
    @DecimalMin(value = "0", message = "Suku bunga default tidak boleh negatif")
        BigDecimal sukuBungaFlatDefault,
    @Valid List<ProdukBiayaItemRequest> biaya) {}
