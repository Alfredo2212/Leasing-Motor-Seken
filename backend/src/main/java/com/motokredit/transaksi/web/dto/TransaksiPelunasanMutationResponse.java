package com.motokredit.transaksi.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.printvalidasi.PrintValidasiHeader;

/**
 * {@code status}: {@code POSTED} atau {@code MENUNGGU_OTOR}. {@code printValidasi} hanya terisi jika
 * POSTED dan header berhasil disusun.
 */
public record TransaksiPelunasanMutationResponse(
    String message,
    String status,
    TransaksiEarlyPayoffResponse earlyPayoff,
    OtorisasiRequestResponse otorisasiRequest,
    PrintValidasiHeader printValidasi) {

  public static TransaksiPelunasanMutationResponse menunggu(
      String message,
      TransaksiEarlyPayoffResponse body,
      OtorisasiRequestResponse req) {
    return new TransaksiPelunasanMutationResponse(message, "MENUNGGU_OTOR", body, req, null);
  }

  public static TransaksiPelunasanMutationResponse posted(
      String message, TransaksiEarlyPayoffResponse body, PrintValidasiHeader printValidasi) {
    return new TransaksiPelunasanMutationResponse(message, "POSTED", body, null, printValidasi);
  }
}
