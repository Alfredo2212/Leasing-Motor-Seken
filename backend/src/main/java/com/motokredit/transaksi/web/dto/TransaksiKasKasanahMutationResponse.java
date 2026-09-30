package com.motokredit.transaksi.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;

public record TransaksiKasKasanahMutationResponse(
    String message,
    String status,
    TransaksiKasKasanahResponse movement,
    OtorisasiRequestResponse otorisasiRequest) {

  public static TransaksiKasKasanahMutationResponse posted(
      String message, TransaksiKasKasanahResponse movement) {
    return new TransaksiKasKasanahMutationResponse(message, "POSTED", movement, null);
  }

  public static TransaksiKasKasanahMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TransaksiKasKasanahMutationResponse(message, "MENUNGGU_OTOR", null, request);
  }
}
