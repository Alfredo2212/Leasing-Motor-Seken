package com.motokredit.transaksi.web.dto;

import java.math.BigDecimal;

public record TransaksiLedgerLokalLineResponse(
    int lineNo, String side, Long coaId, BigDecimal nominal, String keterangan) {}
