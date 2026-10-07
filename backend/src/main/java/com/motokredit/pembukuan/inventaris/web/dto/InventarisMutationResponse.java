package com.motokredit.pembukuan.inventaris.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;

public record InventarisMutationResponse(
    String message,
    String status,
    TransaksiInventarisResponse inventaris,
    OtorisasiRequestResponse otorisasiRequest) {

  public static InventarisMutationResponse aktif(
      String message, TransaksiInventarisResponse inventaris) {
    return new InventarisMutationResponse(
        message, TransaksiAmorStatuses.AKTIF, inventaris, null);
  }

  public static InventarisMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new InventarisMutationResponse(
        message, TransaksiAmorStatuses.MENUNGGU_OTOR, null, request);
  }

  public static InventarisMutationResponse selesai(
      String message, TransaksiInventarisResponse inventaris) {
    return new InventarisMutationResponse(
        message, TransaksiAmorStatuses.SELESAI, inventaris, null);
  }
}
