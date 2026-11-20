package com.motokredit.collector.service;

import java.math.BigDecimal;

public record CollectorNorekRow(
    Long debtorId,
    String cif,
    String nama,
    String norek,
    int hariTunggak,
    Short kol,
    BigDecimal saldoTitipan) {}
