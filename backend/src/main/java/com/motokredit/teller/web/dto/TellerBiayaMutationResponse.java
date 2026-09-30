package com.motokredit.teller.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;

public record TellerBiayaMutationResponse(
    String message,
    String status,
    TellerExpenseResponse expense,
    OtorisasiRequestResponse otorisasiRequest) {

  public static TellerBiayaMutationResponse posted(
      String message, TellerExpenseResponse expense) {
    return new TellerBiayaMutationResponse(message, "POSTED", expense, null);
  }

  public static TellerBiayaMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TellerBiayaMutationResponse(message, "MENUNGGU_OTOR", null, request);
  }
}
