package com.motokredit.transaksi.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/**
 * Ledger Lokal multi-line: array {@code lines} (side D|C + COA + nominal + keterangan). Overlimit:
 * assignee + jalur; MEJA wajib password.
 */
public record CreateTransaksiLedgerLokalRequest(
    @NotEmpty(message = "Minimal satu baris Debet dan satu baris Kredit")
        @Valid
        List<LedgerLokalLineRequest> lines,
    Long assigneeUserId,
    String jalur,
    String password) {}
