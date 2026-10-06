package com.motokredit.laporan.inventaris.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Detail jadwal amortisasi dari baris tersimpan (bukan recompute generator).
 *
 * <p>Field ringkas header untuk modal preview/live.
 */
public record LaporanInventarisJadwalResponse(
    Long id,
    String nomorInventaris,
    String jenis,
    LocalDate tanggalSet,
    String keterangan,
    BigDecimal nominal,
    int jangkaWaktuBulan,
    String modeAmor,
    String amorMulai,
    String amorMulaiLabel,
    String status,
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
    LocalDate jtoAwal,
    LocalDate jtoAkhir,
    int bulanKe,
    BigDecimal sudahDiamor,
    BigDecimal sisa,
    List<LaporanInventarisJadwalLineResponse> jadwal) {}
