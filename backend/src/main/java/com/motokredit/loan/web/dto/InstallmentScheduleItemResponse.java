package com.motokredit.loan.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record InstallmentScheduleItemResponse(
    Long id,
    int noAngsuran,
    LocalDate tglJatuhTempo,
    BigDecimal pokok,
    BigDecimal bunga,
    BigDecimal total,
    BigDecimal sisaPokok,
    BigDecimal sisaBunga,
    BigDecimal denda,
    int hariTunggak,
    int hariTunggakLibur,
    String status) {}
