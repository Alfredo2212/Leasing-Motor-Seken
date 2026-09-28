package com.motokredit.master.web.dto;

public record ProdukResponse(
    Long id,
    String kode,
    String nama,
    boolean aktif,
    String keterangan
) {
}
