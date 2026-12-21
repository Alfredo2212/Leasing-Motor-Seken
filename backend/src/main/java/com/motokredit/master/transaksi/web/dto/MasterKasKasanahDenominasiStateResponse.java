package com.motokredit.master.transaksi.web.dto;

import com.motokredit.transaksi.web.dto.KasKasanahDenominasiQtyResponse;
import java.math.BigDecimal;
import java.util.List;

public record MasterKasKasanahDenominasiStateResponse(
    String kodeCabang,
    BigDecimal saldoKasKasanah,
    boolean pendingOtorKasKasanah,
    List<KasKasanahDenominasiQtyResponse> pecahan) {}
