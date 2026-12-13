package com.motokredit.transaksi.web.dto;

import java.math.BigDecimal;

/** Satu baris sumber multi-line (Ledger Lokal) pada preview lookup reversal. */
public record TransaksiReversalLookupLineResponse(
    int lineNo,
    String side,
    Long coaId,
    BigDecimal nominal,
    String keterangan,
    /** Tag cabang bila baris jurnal sumber nomor+COA+sisi-nya cocok. */
    String kodeCabang) {}
