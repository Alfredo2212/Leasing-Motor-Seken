package com.motokredit.transaksi.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record TransaksiLedgerLokalResponse(
    Long id,
    String txnCode,
    BigDecimal nominal,
    LocalDate tanggalTransaksi,
    String status,
    String kodeTransaksi,
    Instant createdAt,
    List<TransaksiLedgerLokalLineResponse> lines) {}
