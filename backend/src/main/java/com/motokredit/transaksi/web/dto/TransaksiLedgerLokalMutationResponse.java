package com.motokredit.transaksi.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;

public record TransaksiLedgerLokalMutationResponse(
    String message,
    String status,
    TransaksiLedgerLokalResponse movement,
    OtorisasiRequestResponse otorisasiRequest) {

  public static TransaksiLedgerLokalMutationResponse posted(
      String message, TransaksiLedgerLokalResponse movement) {
    return new TransaksiLedgerLokalMutationResponse(message, "POSTED", movement, null);
  }

  public static TransaksiLedgerLokalMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TransaksiLedgerLokalMutationResponse(message, "MENUNGGU_OTOR", null, request);
  }
}
