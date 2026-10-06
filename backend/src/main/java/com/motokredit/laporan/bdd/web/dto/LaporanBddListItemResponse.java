package com.motokredit.laporan.bdd.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Satu baris Laporan BDD = satu dokumen ({@code transaksi_bdd}).
 *
 * <p>Tanpa nomor inventaris / id internal di kolom tampilan (id hanya untuk aksi jadwal).
 *
 * <p>Progress: {@code bulanKe} = jumlah baris amor POSTED; {@code sudahDiamor} = sum nominal
 * POSTED; {@code sisa} = nominal − sudahDiamor. Mode amor selalu Flat.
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
    Long userId,
    String userUsername,
    String userNama) {}
