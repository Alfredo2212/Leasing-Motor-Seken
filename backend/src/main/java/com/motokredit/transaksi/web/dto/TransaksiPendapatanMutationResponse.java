package com.motokredit.transaksi.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.printvalidasi.PrintValidasiHeader;

/**
 * {@code status}: {@code POSTED} atau {@code MENUNGGU_OTOR}. {@code income} null jika masih
 * menunggu otor. {@code printValidasi} hanya terisi jika POSTED dan header berhasil disusun.
 */
public record TransaksiPendapatanMutationResponse(
    String message,
    String status,
    TransaksiIncomeResponse income,
    OtorisasiRequestResponse otorisasiRequest,
    PrintValidasiHeader printValidasi) {

  public static TransaksiPendapatanMutationResponse posted(
      String message, TransaksiIncomeResponse income) {
    return posted(message, income, null);
  }

  public static TransaksiPendapatanMutationResponse posted(
      String message, TransaksiIncomeResponse income, PrintValidasiHeader printValidasi) {
    return new TransaksiPendapatanMutationResponse(message, "POSTED", income, null, printValidasi);
  }

  public static TransaksiPendapatanMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TransaksiPendapatanMutationResponse(message, "MENUNGGU_OTOR", null, request, null);
  }
}
