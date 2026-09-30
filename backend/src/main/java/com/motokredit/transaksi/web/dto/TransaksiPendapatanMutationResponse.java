package com.motokredit.transaksi.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;

public record TransaksiPendapatanMutationResponse(
    String message,
    String status,
    TransaksiIncomeResponse income,
    OtorisasiRequestResponse otorisasiRequest) {

  public static TransaksiPendapatanMutationResponse posted(
      String message, TransaksiIncomeResponse income) {
    return new TransaksiPendapatanMutationResponse(message, "POSTED", income, null);
  }

  public static TransaksiPendapatanMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TransaksiPendapatanMutationResponse(message, "MENUNGGU_OTOR", null, request);
  }
}
