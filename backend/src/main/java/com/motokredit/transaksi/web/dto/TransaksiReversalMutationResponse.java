package com.motokredit.transaksi.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.printvalidasi.PrintValidasiHeader;

/**
 * {@code status}: {@code POSTED} atau {@code MENUNGGU_OTOR}. {@code printValidasi} hanya terisi jika
 * POSTED dan header berhasil disusun.
 */
public record TransaksiReversalMutationResponse(
    String message,
    String status,
    TransaksiReversalResponse reversal,
    OtorisasiRequestResponse otorisasiRequest,
    PrintValidasiHeader printValidasi) {

  public static TransaksiReversalMutationResponse posted(
      String message, TransaksiReversalResponse reversal) {
    return posted(message, reversal, null);
  }

  public static TransaksiReversalMutationResponse posted(
      String message, TransaksiReversalResponse reversal, PrintValidasiHeader printValidasi) {
    return new TransaksiReversalMutationResponse(message, "POSTED", reversal, null, printValidasi);
  }

  public static TransaksiReversalMutationResponse menunggu(
      String message, TransaksiReversalResponse reversal, OtorisasiRequestResponse request) {
    return new TransaksiReversalMutationResponse(
        message, "MENUNGGU_OTOR", reversal, request, null);
  }
}
