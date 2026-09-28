package com.motokredit.otorisasi.web.dto;

public record OtorisasiMutationResponse(
    String message, OtorisasiRequestResponse request, String loanStatus) {}
