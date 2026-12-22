package com.motokredit.transaksi.web.dto;

import java.util.List;

/**
 * Referensi vault Kas Kasanah home cabang teller login. Tidak mengekspos cabang lain.
 */
public record KasKasanahVaultResponse(
    String kodeCabang,
    boolean pendingOtorKasKasanah,
    List<KasKasanahDenominasiQtyResponse> pecahan) {}
