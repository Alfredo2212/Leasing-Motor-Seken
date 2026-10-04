package com.motokredit.pembukuan.rincianaba.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record RincianAbaDepositoPerpanjanganItemResponse(
    Long id,
    Integer urutan,
    LocalDate tanggalJtoAwal,
    LocalDate tanggalJtoBaru,
    BigDecimal bungaPa,
    Instant createdAt) {}
