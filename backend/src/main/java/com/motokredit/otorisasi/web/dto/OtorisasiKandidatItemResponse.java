package com.motokredit.otorisasi.web.dto;

public record OtorisasiKandidatItemResponse(
    Long userId, String username, String fullName, boolean online) {}
