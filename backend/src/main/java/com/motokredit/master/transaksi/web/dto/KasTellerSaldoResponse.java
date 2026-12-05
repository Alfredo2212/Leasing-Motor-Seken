package com.motokredit.master.transaksi.web.dto;

import java.math.BigDecimal;

/** Saldo Kas Teller / leaf COA — untuk UI transaksi. */
public record KasTellerSaldoResponse(
    Long coaId,
    BigDecimal saldo,
    String kode,
    String nama,
    /** True jika leaf dicentang Transaksi dengan saldo 0 (jurnal boleh meski saldo tidak cukup). */
    boolean transaksiSaldoNol) {}
