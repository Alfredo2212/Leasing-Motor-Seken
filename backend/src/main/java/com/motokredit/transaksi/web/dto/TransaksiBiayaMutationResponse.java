package com.motokredit.transaksi.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.printvalidasi.PrintValidasiHeader;

/**
 * {@code status}: {@code POSTED} atau {@code MENUNGGU_OTOR}. {@code expense} null jika masih
 * menunggu otor. {@code printValidasi} hanya terisi jika POSTED dan header berhasil disusun.
 */
public record TransaksiBiayaMutationResponse(
    String message,
    String status,
    TransaksiExpenseResponse expense,
    OtorisasiRequestResponse otorisasiRequest,
    PrintValidasiHeader printValidasi) {

  public static TransaksiBiayaMutationResponse posted(
      String message, TransaksiExpenseResponse expense) {
    return posted(message, expense, null);
  }

  public static TransaksiBiayaMutationResponse posted(
      String message, TransaksiExpenseResponse expense, PrintValidasiHeader printValidasi) {
    return new TransaksiBiayaMutationResponse(message, "POSTED", expense, null, printValidasi);
  }

  public static TransaksiBiayaMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TransaksiBiayaMutationResponse(message, "MENUNGGU_OTOR", null, request, null);
  }
}
