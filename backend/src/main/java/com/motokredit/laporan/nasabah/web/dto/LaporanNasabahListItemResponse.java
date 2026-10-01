package com.motokredit.laporan.nasabah.web.dto;

import java.math.BigDecimal;

/**
 * Satu baris console Laporan Nasabah (satu CIF / debitur COMPLETE).
 *
 * <p>{@code jumlahRekening} = jumlah kontrak kredit dengan status ≠ {@code DRAFT_INPUT}
 * (ACTIVE, PAID_OFF, MENUNGGU_OTORISASI_DROPPING, DITOLAK, dll.).
 *
 * <p>{@code outstandingTotal} = SUM {@code contract_balances.saldo_berjalan} untuk kontrak
 * yang sama (0 jika tidak ada balance / rekening).
 */
public record LaporanNasabahListItemResponse(
    Long debiturId,
    String cif,
    String nik,
    String namaLengkap,
    String nomorHandphone,
    boolean aktif,
    long jumlahRekening,
    BigDecimal outstandingTotal) {}
