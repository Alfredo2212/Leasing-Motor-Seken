package com.motokredit.laporan.transaksi.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Layer 2 detail No. Transaksi ({@code kodeTransaksi}). Field nullable OK — isi sesuai jenis
 * transaksi. {@code lines} kosong + {@code journalMissing}/{@code peringatan} bila jurnal tidak
 * ketemu (header tetap dikembalikan).
 */
public record LaporanTransaksiDetailResponse(
    LocalDate tanggalSistem,
    String kodeTransaksi,
    String txnCode,
    String jenisLabel,
    String status,
    LocalDate tanggal,
    Instant waktu,
    /** Metode (tunai/non-tunai) bila ada di entitas setoran/penarikan. */
    String metode,
    /** Channel (TUNAI/NON_TUNAI/TITIPAN) bila ada di pendapatan/biaya. */
    String channel,
    /** Varian jenis (mis. PENERIMAAN/PENGEMBALIAN kas kasanah). */
    String jenis,
    Long userId,
    String userUsername,
    String userNama,
    Long debiturId,
    String cif,
    String namaNasabah,
    String norek,
    /** Rekening tujuan (pemindahbukuan). */
    String norekTujuan,
    Long loanContractId,
    Long loanContractIdTujuan,
    String noKontrak,
    String noKontrakTujuan,
    BigDecimal nominal,
    /** Keterangan dari entitas transaksi. */
    String keterangan,
    /** Keterangan sistem dari journal entry (nullable). */
    String keteranganSistem,
    /** Keterangan user dari journal entry (nullable); DB column still keterangan_teller. */
    String keteranganUser,
    Long coaDebitId,
    String coaDebitKode,
    String coaDebitNama,
    Long coaCreditId,
    String coaCreditKode,
    String coaCreditNama,
    /** Hanya XX=14: tabel sumber yang di-reversal. */
    String sourceTable,
    Long sourceId,
    String sourceTxnCode,
    /** No. Transaksi asal yang di-reversal (bila XX=14). */
    String kodeTransaksiAsal,
    /** Bila status REVERSED: No. Transaksi reversal (XX=14) yang terkait. */
    String kodeTransaksiReversal,
    Long journalEntryId,
    LocalDate journalBusinessDate,
    String journalEventType,
    /** User pengolah jurnal; null jika jurnal hilang. */
    Long journalCreatedByUserId,
    /** Username login pengolah, atau {@code SISTEM}; null jika jurnal hilang. */
    String journalCreatedByUsername,
    /** User otor jurnal; null jika tanpa otor / jurnal hilang. */
    Long journalAuthorizedByUserId,
    /** Username login otor, atau {@code -}; null jika jurnal hilang. */
    String journalAuthorizedByUsername,
    boolean journalMissing,
    String peringatan,
    List<LaporanTransaksiJournalLineResponse> lines) {}
