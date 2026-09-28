package com.motokredit.teller.web.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TellerPelunasanLineResponse(
    Long scheduleId,
    int noAngsuran,
    LocalDate tglJatuhTempo,
    String status,
    BigDecimal pokokJadwal,
    BigDecimal bungaJadwal,
    BigDecimal dendaJadwal,
    BigDecimal pokokHitung,
    BigDecimal bungaHitung,
    BigDecimal dendaHitung,
    String catatanBunga) {}
