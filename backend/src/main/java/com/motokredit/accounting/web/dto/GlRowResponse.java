package com.motokredit.accounting.web.dto;

import java.math.BigDecimal;

public record GlRowResponse(
    Long coaId,
    String kode,
    String nama,
    String rootLabel,
    BigDecimal saldoDebet,
    BigDecimal saldoKredit,
    BigDecimal saldo) {}
