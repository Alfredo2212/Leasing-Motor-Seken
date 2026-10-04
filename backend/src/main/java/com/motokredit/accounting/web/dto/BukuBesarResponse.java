package com.motokredit.accounting.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Response mutasi Buku Besar per leaf COA (pure GL dari journal_lines). */
public record BukuBesarResponse(
    Long coaId,
    String kode,
    String nama,
    String rootLabel,
    LocalDate from,
    LocalDate to,
    LocalDate tanggalSistem,
    BigDecimal saldoAwal,
    BigDecimal totalDebet,
    BigDecimal totalKredit,
    BigDecimal saldoAkhir,
    List<BukuBesarItemDto> items) {}
