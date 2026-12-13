package com.motokredit.laporan.transaksi.web.dto;

import java.math.BigDecimal;

/** Satu baris posting COA (Dr/Cr) di Layer 2 Laporan Transaksi. */
public record LaporanTransaksiJournalLineResponse(
    short lineNo,
    String coaKode,
    String coaNama,
    String side,
    BigDecimal nominal,
    String keteranganSistem,
    String keteranganUser,
    /** Tag cabang baris jurnal. Null bila baris belum bertag. */
    String kodeCabang) {}
