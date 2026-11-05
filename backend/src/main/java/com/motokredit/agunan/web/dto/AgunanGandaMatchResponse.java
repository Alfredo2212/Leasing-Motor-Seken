package com.motokredit.agunan.web.dto;

/** Satu agunan pada kredit ACTIVE yang nomor rangka, mesin, dan BPKB-nya sama. */
public record AgunanGandaMatchResponse(
    String nomorRangka,
    String nomorMesin,
    String bpkbNomor,
    String noReferensiInternal,
    String nomorKontrak,
    String namaNasabah) {}
