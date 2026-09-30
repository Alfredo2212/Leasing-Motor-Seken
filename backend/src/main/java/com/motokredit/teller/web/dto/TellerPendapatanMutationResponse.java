package com.motokredit.teller.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;

public record TellerPendapatanMutationResponse(
    String message,
    String status,
    TellerIncomeResponse income,
    OtorisasiRequestResponse otorisasiRequest) {

  public static TellerPendapatanMutationResponse posted(
      String message, TellerIncomeResponse income) {
    return new TellerPendapatanMutationResponse(message, "POSTED", income, null);
  }

  public static TellerPendapatanMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TellerPendapatanMutationResponse(message, "MENUNGGU_OTOR", null, request);
  }
}
