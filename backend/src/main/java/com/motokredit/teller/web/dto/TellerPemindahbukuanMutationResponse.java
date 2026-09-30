package com.motokredit.teller.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;

/**
 * {@code status}: {@code POSTED} atau {@code MENUNGGU_OTOR}.
 * {@code transfer} null jika masih menunggu otor.
 */
public record TellerPemindahbukuanMutationResponse(
    String message,
    String status,
    TellerTransferResponse transfer,
    OtorisasiRequestResponse otorisasiRequest) {

  public static TellerPemindahbukuanMutationResponse posted(
      String message, TellerTransferResponse transfer) {
    return new TellerPemindahbukuanMutationResponse(message, "POSTED", transfer, null);
  }

  public static TellerPemindahbukuanMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TellerPemindahbukuanMutationResponse(message, "MENUNGGU_OTOR", null, request);
  }
}
