package com.motokredit.teller.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;

/**
 * {@code status}: {@code POSTED} atau {@code MENUNGGU_OTOR}.
 */
public record TellerReversalMutationResponse(
    String message,
    String status,
    TellerReversalResponse reversal,
    OtorisasiRequestResponse otorisasiRequest) {

  public static TellerReversalMutationResponse posted(
      String message, TellerReversalResponse reversal) {
    return new TellerReversalMutationResponse(message, "POSTED", reversal, null);
  }

  public static TellerReversalMutationResponse menunggu(
      String message, TellerReversalResponse reversal, OtorisasiRequestResponse request) {
    return new TellerReversalMutationResponse(message, "MENUNGGU_OTOR", reversal, request);
  }
}
