package com.motokredit.laporan.transaksi.web.dto;

import java.math.BigDecimal;

/** Satu baris posting COA (Dr/Cr) di Layer 2 Laporan Transaksi Teller. */
public record LaporanTransaksiTellerJournalLineResponse(
    short lineNo, String coaKode, String coaNama, String side, BigDecimal nominal) {}
