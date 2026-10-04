package com.motokredit.pembukuan.rincianaba.web.dto;

import java.math.BigDecimal;
import java.util.List;

public record RincianAbaTabunganLeafResponse(
    Long coaId,
    String coaKode,
    String coaNama,
    BigDecimal coaSaldo,
    /** null jika belum ada baris AKTIF; true/false jika ada (nominal AKTIF vs saldo COA). */
    Boolean balance,
    List<RincianAbaRowResponse> rows) {}
