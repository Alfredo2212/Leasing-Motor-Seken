package com.motokredit.pembukuan.rincianaba.web.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record RincianAbaRowResponse(
    Long id,
    Long coaId,
    String jenis,
    String nomorRekening,
    BigDecimal nominal,
    BigDecimal bungaPa,
    LocalDate tanggalBuka,
    String keteranganSistem,
    String keteranganUser,
    String status,
    String sourceTxnType,
    Long sourceTxnId,
    Instant createdAt,
    Instant updatedAt) {}
