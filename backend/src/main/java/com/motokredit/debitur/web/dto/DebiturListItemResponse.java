package com.motokredit.debitur.web.dto;

import java.time.Instant;

public record DebiturListItemResponse(
    Long id,
    String cif,
    String kodeCabang,
    String nik,
    String namaLengkap,
    String nomorHandphone,
    boolean aktif,
    String status,
    Instant createdAt) {
}
