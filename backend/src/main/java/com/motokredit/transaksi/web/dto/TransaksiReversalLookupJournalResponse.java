package com.motokredit.transaksi.web.dto;

import java.util.List;

/** Satu jurnal sumber pada preview reversal, lengkap dengan baris. */
public record TransaksiReversalLookupJournalResponse(
    Long journalEntryId,
    String eventType,
    String keterangan,
    List<TransaksiReversalLookupLineResponse> lines) {}
