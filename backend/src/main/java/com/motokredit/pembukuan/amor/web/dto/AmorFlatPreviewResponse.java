package com.motokredit.pembukuan.amor.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Dry-run jadwal amortisasi flat — tidak persist. {@code totalJadwal} harus = {@code nominal}.
 */
public record AmorFlatPreviewResponse(
    LocalDate tanggalSet,
    String amorMulai,
    String modeAmor,
    BigDecimal nominal,
    Integer jangkaWaktuBulan,
    BigDecimal totalJadwal,
    boolean seimbang,
    Long coaPair1DebetId,
    Long coaPair1KreditId,
    Long coaPair2DebetId,
    Long coaPair2KreditId,
    List<AmorFlatPreviewRow> jadwal) {}
