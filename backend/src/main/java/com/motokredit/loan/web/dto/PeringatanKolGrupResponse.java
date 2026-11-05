package com.motokredit.loan.web.dto;

/**
 * Baca saja sebelum Ajukan / Setuju dropping. {@code perluPeringatan} false berarti tidak ada
 * dialog. Dropping tidak ditolak dari hasil ini.
 */
public record PeringatanKolGrupResponse(
    boolean perluPeringatan, Short kol, String cif, String nama) {}
