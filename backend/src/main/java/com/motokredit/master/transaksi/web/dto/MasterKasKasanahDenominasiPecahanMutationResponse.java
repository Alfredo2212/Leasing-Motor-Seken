package com.motokredit.master.transaksi.web.dto;

import com.motokredit.transaksi.web.dto.KasKasanahDenominasiQtyResponse;

public record MasterKasKasanahDenominasiPecahanMutationResponse(
    String message, KasKasanahDenominasiQtyResponse pecahan) {}
