package com.motokredit.laporan.bdd.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Satu baris Laporan BDD = satu dokumen ({@code transaksi_bdd}).
 *
 * <p>Tanpa nomor inventaris / id internal di kolom tampilan (id hanya untuk aksi jadwal).
 *
 * <p>{@code nominal} = Nilai Pengadaan (label UI). {@code susut}/{@code susutAkhir} = nominal
 * baris amor pertama/terakhir (Σ jadwal = nominal; tidak ada residu Rp1). Progress ({@code
 * bulanKe}, {@code sudahDiamor}, {@code sisa}, {@code status}) dihitung as-of posisi tanggal.
 * Mode amor selalu Flat.
 */
public record LaporanBddListItemResponse(
    Long id,
    LocalDate tanggalSet,
    String keterangan,
    BigDecimal nominal,
    int jangkaWaktuBulan,
    String modeAmor,
    String amorMulai,
    String amorMulaiLabel,
    LocalDate jtoAwal,
    LocalDate jtoAkhir,
    Long coaPair1DebetId,
    String coaPair1DebetKode,
    String coaPair1DebetNama,
    Long coaPair1KreditId,
    String coaPair1KreditKode,
    String coaPair1KreditNama,
    Long coaPair2DebetId,
    String coaPair2DebetKode,
    String coaPair2DebetNama,
    Long coaPair2KreditId,
    String coaPair2KreditKode,
    String coaPair2KreditNama,
    String status,
    int bulanKe,
    BigDecimal sudahDiamor,
    BigDecimal sisa,
    BigDecimal susut,
    BigDecimal susutAkhir,
    Long userId,
    String userUsername,
    String userNama,
    /** Home cabang user pembuat — untuk kolom Cabang mode {@code 000}. */
    String kodeCabang,
    /** Username otor (snapshot SETUJU), atau {@code -}. */
    String otorUsername) {}
