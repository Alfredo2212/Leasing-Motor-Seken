package com.motokredit.transaksi.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.printvalidasi.PrintValidasiHeader;

/**
 * {@code status}: {@code POSTED} atau {@code MENUNGGU_OTOR}. {@code printValidasi} hanya terisi jika
 * POSTED dan header berhasil disusun.
 */
public record TransaksiLedgerLokalMutationResponse(
    String message,
    String status,
    TransaksiLedgerLokalResponse movement,
    OtorisasiRequestResponse otorisasiRequest,
    PrintValidasiHeader printValidasi) {

  public static TransaksiLedgerLokalMutationResponse posted(
      String message, TransaksiLedgerLokalResponse movement) {
    return posted(message, movement, null);
  }

  public static TransaksiLedgerLokalMutationResponse posted(
      String message, TransaksiLedgerLokalResponse movement, PrintValidasiHeader printValidasi) {
    return new TransaksiLedgerLokalMutationResponse(
        message, "POSTED", movement, null, printValidasi);
  }

  public static TransaksiLedgerLokalMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TransaksiLedgerLokalMutationResponse(
        message, "MENUNGGU_OTOR", null, request, null);
  }
}
