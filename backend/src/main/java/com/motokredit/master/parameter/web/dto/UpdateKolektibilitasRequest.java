package com.motokredit.master.parameter.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record UpdateKolektibilitasRequest(
    @NotNull(message = "Baris kolektibilitas wajib diisi")
    @Size(min = 5, max = 5, message = "Kolektibilitas harus tepat 5 baris KOL1–5")
    @Valid
    List<KolekRowDto> rows
) {
}
