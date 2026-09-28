package com.motokredit.master.parameter.web.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public record UpdateHariLiburRequest(
    @NotNull(message = "Libur fix wajib diisi")
    List<Integer> liburFixDays,

    @NotNull(message = "Libur tambahan wajib diisi")
    List<LocalDate> liburTambahan,

    @NotNull(message = "Hari masuk override wajib diisi")
    List<LocalDate> hariMasukOverride
) {
}
