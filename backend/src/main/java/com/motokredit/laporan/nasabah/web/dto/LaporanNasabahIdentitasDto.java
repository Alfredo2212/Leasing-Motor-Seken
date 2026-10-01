package com.motokredit.laporan.nasabah.web.dto;

/**
 * Ringkasan identitas nasabah untuk Layer 2 Laporan Nasabah.
 *
 * <p>{@code alamatRingkas} diambil dari alamat domisili (jika berbeda KTP & terisi) atau KTP.
 */
public record LaporanNasabahIdentitasDto(
    String cif,
    String nik,
    String nama,
    String hp,
    String alamatRingkas,
    boolean aktif,
    String status) {}
