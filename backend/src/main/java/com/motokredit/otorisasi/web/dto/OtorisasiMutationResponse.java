package com.motokredit.otorisasi.web.dto;

import com.motokredit.printvalidasi.PrintValidasiHeader;

public record OtorisasiMutationResponse(
    String message,
    OtorisasiRequestResponse request,
    String loanStatus,
    String nomorKontrak,
    String nomorRekeningKredit,
    PrintValidasiHeader printValidasi) {

  public OtorisasiMutationResponse(
      String message, OtorisasiRequestResponse request, String loanStatus) {
    this(message, request, loanStatus, null, null, null);
  }

  public OtorisasiMutationResponse(
      String message,
      OtorisasiRequestResponse request,
      String loanStatus,
      String nomorKontrak,
      String nomorRekeningKredit) {
    this(message, request, loanStatus, nomorKontrak, nomorRekeningKredit, null);
  }

  public OtorisasiMutationResponse withPrintValidasi(PrintValidasiHeader header) {
    return new OtorisasiMutationResponse(
        message, request, loanStatus, nomorKontrak, nomorRekeningKredit, header);
  }
}
