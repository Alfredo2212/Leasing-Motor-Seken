package com.motokredit.penomoran.web.dto;

public record PenomoranResponse(
    String kodeTengahKontrak,
    String prefixRekening,
    boolean kontrakPernahTerbit,
    boolean rekeningPernahTerbit,
    boolean kodeTengahLocked,
    boolean prefixLocked,
    String previewKontrak,
    String previewRekening
) {
}
