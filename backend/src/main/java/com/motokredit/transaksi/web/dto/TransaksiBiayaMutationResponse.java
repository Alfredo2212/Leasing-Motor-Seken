package com.motokredit.transaksi.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;

public record TransaksiBiayaMutationResponse(
    String message,
    String status,
    TransaksiExpenseResponse expense,
    OtorisasiRequestResponse otorisasiRequest) {

  public static TransaksiBiayaMutationResponse posted(
      String message, TransaksiExpenseResponse expense) {
    return new TransaksiBiayaMutationResponse(message, "POSTED", expense, null);
  }

  public static TransaksiBiayaMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TransaksiBiayaMutationResponse(message, "MENUNGGU_OTOR", null, request);
  }
}
