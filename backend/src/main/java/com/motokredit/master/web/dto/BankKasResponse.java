package com.motokredit.master.web.dto;

public record BankKasResponse(
    Long id,
    String kode,
    String nama,
    String tipe,
    boolean aktif,
    String keterangan
) {
}
