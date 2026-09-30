package com.motokredit.transaksi.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;

/**
 * {@code status}: {@code POSTED} (saldo naik) atau {@code MENUNGGU_OTOR} (belum deposit).
 * {@code deposit} null jika masih menunggu otor.
 */
public record TransaksiSetoranMutationResponse(
    String message,
    String status,
    TransaksiDepositResponse deposit,
    OtorisasiRequestResponse otorisasiRequest) {

  public static TransaksiSetoranMutationResponse posted(String message, TransaksiDepositResponse deposit) {
    return new TransaksiSetoranMutationResponse(message, "POSTED", deposit, null);
  }

  public static TransaksiSetoranMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TransaksiSetoranMutationResponse(message, "MENUNGGU_OTOR", null, request);
  }
}
