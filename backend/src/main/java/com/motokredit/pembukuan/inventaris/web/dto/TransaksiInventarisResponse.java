package com.motokredit.pembukuan.inventaris.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record TransaksiInventarisResponse(
    Long id,
    String nomorInventaris,
    String jenis,
    String keterangan,
    BigDecimal nominal,
    int jangkaWaktuBulan,
    String amorMulai,
    LocalDate tanggalSet,
    String status,
    Long coaPair1DebetId,
    Long coaPair1KreditId,
    Long coaPair2DebetId,
    Long coaPair2KreditId,
    Long pair1JournalEntryId,
    Instant createdAt) {}
