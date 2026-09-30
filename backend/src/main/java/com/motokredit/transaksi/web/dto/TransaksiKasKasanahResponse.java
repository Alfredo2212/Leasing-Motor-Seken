package com.motokredit.transaksi.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record TransaksiKasKasanahResponse(
    Long id,
    String jenis,
    String txnCode,
    BigDecimal nominal,
    String keterangan,
    LocalDate tanggalTransaksi,
    String status,
    Long coaDebitId,
    Long coaCreditId,
    String kodeTransaksi,
    Instant createdAt) {}
