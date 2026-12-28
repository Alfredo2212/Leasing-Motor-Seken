package com.motokredit.pembukuan.bdd.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;
import com.motokredit.printvalidasi.PrintValidasiHeader;

/**
 * {@code printValidasi} hanya terisi jika Pair 1 AKTIF dan header berhasil disusun. MENUNGGU_OTOR
 * selalu {@code null}.
 */
public record BddMutationResponse(
    String message,
    String status,
    TransaksiBddResponse bdd,
    OtorisasiRequestResponse otorisasiRequest,
    PrintValidasiHeader printValidasi) {

  public static BddMutationResponse aktif(
      String message, TransaksiBddResponse bdd, PrintValidasiHeader printValidasi) {
    return new BddMutationResponse(message, TransaksiAmorStatuses.AKTIF, bdd, null, printValidasi);
  }

  public static BddMutationResponse menunggu(String message, OtorisasiRequestResponse request) {
    return new BddMutationResponse(
        message, TransaksiAmorStatuses.MENUNGGU_OTOR, null, request, null);
  }
}
