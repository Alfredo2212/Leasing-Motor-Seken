package com.motokredit.pembukuan.amor.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Dry-run jadwal amortisasi flat — tidak persist.
 *
 * <p>BDD: {@code totalJadwal} = {@code nominal}, {@code penyisihanAsetAktif} = 0. Inventaris: {@code
 * totalJadwal} = {@code nominal} − 1, {@code penyisihanAsetAktif} = 1.
 */
public record AmorFlatPreviewResponse(
    LocalDate tanggalSet,
    String amorMulai,
    String modeAmor,
    BigDecimal nominal,
    Integer jangkaWaktuBulan,
    BigDecimal totalJadwal,
    boolean seimbang,
    /** Rp1 residual buku Inventaris (0 untuk BDD). */
    BigDecimal penyisihanAsetAktif,
    Long coaPair1DebetId,
    Long coaPair1KreditId,
    Long coaPair2DebetId,
    Long coaPair2KreditId,
    List<AmorFlatPreviewRow> jadwal) {}
