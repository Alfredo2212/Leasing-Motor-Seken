package com.motokredit.transaksi.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;

/**
 * {@code status}: {@code POSTED} atau {@code MENUNGGU_OTOR}.
 * {@code transfer} null jika masih menunggu otor.
 */
public record TransaksiPemindahbukuanMutationResponse(
    String message,
    String status,
    TransaksiTransferResponse transfer,
    OtorisasiRequestResponse otorisasiRequest) {

  public static TransaksiPemindahbukuanMutationResponse posted(
      String message, TransaksiTransferResponse transfer) {
    return new TransaksiPemindahbukuanMutationResponse(message, "POSTED", transfer, null);
  }

  public static TransaksiPemindahbukuanMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TransaksiPemindahbukuanMutationResponse(message, "MENUNGGU_OTOR", null, request);
  }
}
