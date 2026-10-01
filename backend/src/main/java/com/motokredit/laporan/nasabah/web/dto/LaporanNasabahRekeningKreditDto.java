package com.motokredit.laporan.nasabah.web.dto;

/**
 * Label ringan rekening kredit milik CIF — tanpa saldo / jadwal / agunan.
 *
 * <p>Hanya kontrak status ≠ {@code DRAFT_INPUT}.
 */
public record LaporanNasabahRekeningKreditDto(
    Long loanContractId,
    String nomorRekeningKredit,
    String nomorKontrak,
    String produkKode,
    String produkNama,
    String statusKredit) {}
