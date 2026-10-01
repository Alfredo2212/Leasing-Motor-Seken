package com.motokredit.master.transaksi.web.dto;

import java.math.BigDecimal;

/** Saldo Kas Teller user login — untuk UI transaksi Tunai. */
public record KasTellerSaldoResponse(Long coaId, BigDecimal saldo, String kode, String nama) {}
