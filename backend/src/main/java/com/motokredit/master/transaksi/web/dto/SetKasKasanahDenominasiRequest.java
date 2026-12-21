package com.motokredit.master.transaksi.web.dto;

import java.util.List;

public record SetKasKasanahDenominasiRequest(
    String kodeCabang, List<SetKasKasanahDenominasiItemRequest> items) {}
