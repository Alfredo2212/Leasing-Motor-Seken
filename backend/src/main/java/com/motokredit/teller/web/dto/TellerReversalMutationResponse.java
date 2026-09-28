package com.motokredit.teller.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;

/**
 * {@code status}: {@code POSTED} (deposit REVERSED + saldo turun) atau {@code MENUNGGU_OTOR}.
 */
public record TellerReversalMutationResponse(
    String message,
    String status,
    TellerDepositReversalResponse reversal,
    OtorisasiRequestResponse otorisasiRequest) {

  public static TellerReversalMutationResponse posted(
      String message, TellerDepositReversalResponse reversal) {
    return new TellerReversalMutationResponse(message, "POSTED", reversal, null);
  }

  public static TellerReversalMutationResponse menunggu(
      String message,
      TellerDepositReversalResponse reversal,
      OtorisasiRequestResponse request) {
    return new TellerReversalMutationResponse(message, "MENUNGGU_OTOR", reversal, request);
  }
}
