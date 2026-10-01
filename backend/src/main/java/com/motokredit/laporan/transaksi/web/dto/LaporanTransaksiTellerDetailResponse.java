package com.motokredit.laporan.transaksi.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Layer 2 detail bukti transaksi teller ({@code kodeTransaksi}). Field nullable OK — isi sesuai
 * jenis transaksi. {@code lines} kosong + {@code journalMissing}/{@code peringatan} bila jurnal
 * tidak ketemu (header tetap dikembalikan).
 */
public record LaporanTransaksiTellerDetailResponse(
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
    /** Keterangan teller dari journal entry (nullable). */
    String keteranganTeller,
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
    String kodeTransaksiAsal,
    /** Bila status REVERSED: kode bukti reversal (XX=14) yang terkait. */
    String kodeTransaksiReversal,
    Long journalEntryId,
    LocalDate journalBusinessDate,
    String journalEventType,
    String journalKeterangan,
    boolean journalMissing,
    String peringatan,
    List<LaporanTransaksiTellerJournalLineResponse> lines) {}
