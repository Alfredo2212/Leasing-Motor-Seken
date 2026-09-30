package com.motokredit.teller.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;

/**
 * {@code status}: {@code POSTED} (saldo turun) atau {@code MENUNGGU_OTOR} (belum withdrawal).
 * {@code withdrawal} null jika masih menunggu otor.
 */
public record TellerPenarikanMutationResponse(
    String message,
    String status,
    TellerWithdrawalResponse withdrawal,
    OtorisasiRequestResponse otorisasiRequest) {

  public static TellerPenarikanMutationResponse posted(
      String message, TellerWithdrawalResponse withdrawal) {
    return new TellerPenarikanMutationResponse(message, "POSTED", withdrawal, null);
  }

  public static TellerPenarikanMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TellerPenarikanMutationResponse(message, "MENUNGGU_OTOR", null, request);
  }
}
