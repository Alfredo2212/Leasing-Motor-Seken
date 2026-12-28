package com.motokredit.transaksi.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.printvalidasi.PrintValidasiHeader;

/**
 * {@code status}: {@code POSTED} atau {@code MENUNGGU_OTOR}.
 * {@code transfer} null jika masih menunggu otor. {@code printValidasi} hanya terisi jika POSTED
 * dan header berhasil disusun.
 */
public record TransaksiPemindahbukuanMutationResponse(
    String message,
    String status,
    TransaksiTransferResponse transfer,
    OtorisasiRequestResponse otorisasiRequest,
    PrintValidasiHeader printValidasi) {

  public static TransaksiPemindahbukuanMutationResponse posted(
      String message, TransaksiTransferResponse transfer) {
    return posted(message, transfer, null);
  }

  public static TransaksiPemindahbukuanMutationResponse posted(
      String message, TransaksiTransferResponse transfer, PrintValidasiHeader printValidasi) {
    return new TransaksiPemindahbukuanMutationResponse(
        message, "POSTED", transfer, null, printValidasi);
  }

  public static TransaksiPemindahbukuanMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TransaksiPemindahbukuanMutationResponse(message, "MENUNGGU_OTOR", null, request, null);
  }
}
