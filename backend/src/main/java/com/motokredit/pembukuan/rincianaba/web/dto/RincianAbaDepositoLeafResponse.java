package com.motokredit.pembukuan.rincianaba.web.dto;

import java.math.BigDecimal;
import java.util.List;

/** Leaf COA di bawah induk Non Tunai Deposito + penempatan (AKTIF + NONAKTIF). */
public record RincianAbaDepositoLeafResponse(
    Long coaId,
    String coaKode,
    String coaNama,
    BigDecimal coaSaldo,
    /** true jika sum(nominal AKTIF slice cabang) == saldo COA slice cabang. */
    Boolean balance,
    List<RincianAbaRowResponse> rows) {}
