package com.motokredit.otorisasi.web.dto;

public record UpdateOtorisasiEmailSettingsRequest(
    Boolean masterOn,
    Boolean requestCore,
    Boolean requestEdge,
    Boolean statusCore,
    Boolean statusEdge) {}
