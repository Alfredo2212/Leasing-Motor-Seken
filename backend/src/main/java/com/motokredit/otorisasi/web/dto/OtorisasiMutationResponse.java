package com.motokredit.otorisasi.web.dto;

public record OtorisasiMutationResponse(
    String message,
    OtorisasiRequestResponse request,
    String loanStatus,
    String nomorKontrak,
    String nomorRekeningKredit) {

  public OtorisasiMutationResponse(
      String message, OtorisasiRequestResponse request, String loanStatus) {
    this(message, request, loanStatus, null, null);
  }
}
