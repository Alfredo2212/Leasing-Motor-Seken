package com.motokredit.master.web.dto;

public record PusatResponse(
    Long id,
    String kode,
    String nama,
    boolean aktif
) {
}
