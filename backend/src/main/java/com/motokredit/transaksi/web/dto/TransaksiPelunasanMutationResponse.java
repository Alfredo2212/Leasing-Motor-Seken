package com.motokredit.transaksi.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;

public record TransaksiPelunasanMutationResponse(
    String message,
    String status,
    TransaksiEarlyPayoffResponse earlyPayoff,
    OtorisasiRequestResponse otorisasiRequest) {

  public static TransaksiPelunasanMutationResponse menunggu(
      String message,
      TransaksiEarlyPayoffResponse body,
      OtorisasiRequestResponse req) {
    return new TransaksiPelunasanMutationResponse(message, "MENUNGGU_OTOR", body, req);
  }

  public static TransaksiPelunasanMutationResponse posted(
      String message, TransaksiEarlyPayoffResponse body) {
    return new TransaksiPelunasanMutationResponse(message, "POSTED", body, null);
  }
}
