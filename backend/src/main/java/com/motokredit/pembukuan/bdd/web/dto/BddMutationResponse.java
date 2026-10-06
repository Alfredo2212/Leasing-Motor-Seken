package com.motokredit.pembukuan.bdd.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;

public record BddMutationResponse(
    String message,
    String status,
    TransaksiBddResponse bdd,
    OtorisasiRequestResponse otorisasiRequest) {

  public static BddMutationResponse aktif(String message, TransaksiBddResponse bdd) {
    return new BddMutationResponse(message, TransaksiAmorStatuses.AKTIF, bdd, null);
  }

  public static BddMutationResponse menunggu(String message, OtorisasiRequestResponse request) {
    return new BddMutationResponse(message, TransaksiAmorStatuses.MENUNGGU_OTOR, null, request);
  }
}
