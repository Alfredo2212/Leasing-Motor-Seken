package com.motokredit.transaksi.web.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/** Request POST /api/proses/manual-debet/execute. */
public record ManualDebetExecuteRequest(
    @NotEmpty(message = "Pilih minimal satu angsuran.") List<Long> scheduleIds) {}
