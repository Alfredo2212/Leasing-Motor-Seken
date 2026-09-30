package com.motokredit.teller.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;

public record TellerKasKasanahMutationResponse(
    String message,
    String status,
    TellerKasKasanahResponse movement,
    OtorisasiRequestResponse otorisasiRequest) {

  public static TellerKasKasanahMutationResponse posted(
      String message, TellerKasKasanahResponse movement) {
    return new TellerKasKasanahMutationResponse(message, "POSTED", movement, null);
  }

  public static TellerKasKasanahMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TellerKasKasanahMutationResponse(message, "MENUNGGU_OTOR", null, request);
  }
}
