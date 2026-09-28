package com.motokredit.teller.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;

/**
 * {@code status}: {@code POSTED} (saldo naik) atau {@code MENUNGGU_OTOR} (belum deposit).
 * {@code deposit} null jika masih menunggu otor.
 */
public record TellerSetoranMutationResponse(
    String message,
    String status,
    TellerDepositResponse deposit,
    OtorisasiRequestResponse otorisasiRequest) {

  public static TellerSetoranMutationResponse posted(String message, TellerDepositResponse deposit) {
    return new TellerSetoranMutationResponse(message, "POSTED", deposit, null);
  }

  public static TellerSetoranMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TellerSetoranMutationResponse(message, "MENUNGGU_OTOR", null, request);
  }
}
