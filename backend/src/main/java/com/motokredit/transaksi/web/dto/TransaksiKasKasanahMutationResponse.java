package com.motokredit.transaksi.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.printvalidasi.PrintValidasiHeader;

/**
 * {@code status}: {@code POSTED} atau {@code MENUNGGU_OTOR}. {@code printValidasi} hanya terisi jika
 * POSTED dan header berhasil disusun.
 */
public record TransaksiKasKasanahMutationResponse(
    String message,
    String status,
    TransaksiKasKasanahResponse movement,
    OtorisasiRequestResponse otorisasiRequest,
    PrintValidasiHeader printValidasi) {

  public static TransaksiKasKasanahMutationResponse posted(
      String message, TransaksiKasKasanahResponse movement) {
    return posted(message, movement, null);
  }

  public static TransaksiKasKasanahMutationResponse posted(
      String message, TransaksiKasKasanahResponse movement, PrintValidasiHeader printValidasi) {
    return new TransaksiKasKasanahMutationResponse(
        message, "POSTED", movement, null, printValidasi);
  }

  public static TransaksiKasKasanahMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TransaksiKasKasanahMutationResponse(
        message, "MENUNGGU_OTOR", null, request, null);
  }
}
