package com.motokredit.transaksi.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;

/**
 * {@code status}: {@code POSTED} (saldo turun) atau {@code MENUNGGU_OTOR} (belum withdrawal).
 * {@code withdrawal} null jika masih menunggu otor.
 */
public record TransaksiPenarikanMutationResponse(
    String message,
    String status,
    TransaksiWithdrawalResponse withdrawal,
    OtorisasiRequestResponse otorisasiRequest) {

  public static TransaksiPenarikanMutationResponse posted(
      String message, TransaksiWithdrawalResponse withdrawal) {
    return new TransaksiPenarikanMutationResponse(message, "POSTED", withdrawal, null);
  }

  public static TransaksiPenarikanMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TransaksiPenarikanMutationResponse(message, "MENUNGGU_OTOR", null, request);
  }
}
