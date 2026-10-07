package com.motokredit.pembukuan.inventaris.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Header + pair COA + ringkasan jadwal untuk mode pengaturan (autofill UI).
 *
 * <p>Hanya dikembalikan untuk inventaris status AKTIF dengan jenis yang cocok tab aktif. Tidak
 * memposting jurnal.
 */
public record InventarisPengaturanResponse(
    Long id,
    String nomorInventaris,
    String jenis,
    String keterangan,
    BigDecimal nominal,
    int jangkaWaktuBulan,
    String amorMulai,
    LocalDate tanggalSet,
    String status,
    String modeAmor,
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
    /** Selalu Rp1 untuk Inventaris. */
    BigDecimal penyisihanAsetAktif,
    BigDecimal totalJadwal,
    boolean seimbang,
    LocalDate jtoAwal,
    LocalDate jtoAkhir,
    int bulanKe,
    BigDecimal sudahDiamor,
    BigDecimal sisa,
    List<InventarisPengaturanJadwalRow> jadwal) {}
