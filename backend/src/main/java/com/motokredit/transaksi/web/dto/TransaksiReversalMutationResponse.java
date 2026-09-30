package com.motokredit.transaksi.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;

/**
 * {@code status}: {@code POSTED} atau {@code MENUNGGU_OTOR}.
 */
public record TransaksiReversalMutationResponse(
    String message,
    String status,
    TransaksiReversalResponse reversal,
    OtorisasiRequestResponse otorisasiRequest) {

  public static TransaksiReversalMutationResponse posted(
      String message, TransaksiReversalResponse reversal) {
    return new TransaksiReversalMutationResponse(message, "POSTED", reversal, null);
  }

  public static TransaksiReversalMutationResponse menunggu(
      String message, TransaksiReversalResponse reversal, OtorisasiRequestResponse request) {
    return new TransaksiReversalMutationResponse(message, "MENUNGGU_OTOR", reversal, request);
  }
}
