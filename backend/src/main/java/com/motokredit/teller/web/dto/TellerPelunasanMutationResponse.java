package com.motokredit.teller.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;

public record TellerPelunasanMutationResponse(
    String message,
    String status,
    TellerEarlyPayoffResponse earlyPayoff,
    OtorisasiRequestResponse otorisasiRequest) {

  public static TellerPelunasanMutationResponse menunggu(
      String message,
      TellerEarlyPayoffResponse body,
      OtorisasiRequestResponse req) {
    return new TellerPelunasanMutationResponse(message, "MENUNGGU_OTOR", body, req);
  }

  public static TellerPelunasanMutationResponse posted(
      String message, TellerEarlyPayoffResponse body) {
    return new TellerPelunasanMutationResponse(message, "POSTED", body, null);
  }
}
