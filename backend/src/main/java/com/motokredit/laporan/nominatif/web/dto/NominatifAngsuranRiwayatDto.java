package com.motokredit.laporan.nominatif.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Satu baris riwayat pemotongan per angsuran (auto_debet_allocations). */
public record NominatifAngsuranRiwayatDto(
    Long id,
    String sumber,
    LocalDate businessDate,
    BigDecimal potongPokok,
    BigDecimal potongBunga,
    BigDecimal potongDenda,
    BigDecimal totalPotong,
    BigDecimal saldoTitipanSebelum,
    BigDecimal saldoTitipanSesudah,
    String statusBarisSebelum,
    String statusBarisSesudah,
    String urutanPemotongan,
    Long eodRunId,
    String keterangan) {}
