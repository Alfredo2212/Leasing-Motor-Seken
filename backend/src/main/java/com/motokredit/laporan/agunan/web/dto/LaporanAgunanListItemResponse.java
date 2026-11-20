package com.motokredit.laporan.agunan.web.dto;

import java.math.BigDecimal;

/**
 * Satu baris console Laporan Agunan (satu agunan COMPLETE).
 *
 * <p>{@code nomorRekeningKredit} / identitas debitur null jika agunan belum terikat kredit.
 */
public record LaporanAgunanListItemResponse(
    Long id,
    String nomorPolisi,
    String merk,
    String tipe,
    String nomorRekeningKredit,
    String nomorKontrak,
    String debtorCif,
    String debtorNama,
    BigDecimal nilaiTaksasi,
    long jumlahFoto,
    String kodeCabang) {}
