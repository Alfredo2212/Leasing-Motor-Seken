package com.motokredit.pembukuan.rincianaba.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Opsi dropdown pencairan Deposito (hanya AKTIF pada satu leaf). */
public record RincianAbaDepositoAktifOptionResponse(
    Long id,
    String nomorRekening,
    BigDecimal nominal,
    BigDecimal bungaPa,
    Integer jangkaWaktuBulan,
    LocalDate tanggalBuka,
    LocalDate tanggalJatuhTempo) {}
