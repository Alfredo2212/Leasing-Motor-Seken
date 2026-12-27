package com.motokredit.pembukuan.inventaris.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;
import com.motokredit.printvalidasi.PrintValidasiHeader;

/**
 * {@code printValidasi} hanya terisi jika Pair 1 AKTIF atau penyelesaian SELESAI dan header berhasil
 * disusun. MENUNGGU_OTOR selalu {@code null}.
 */
public record InventarisMutationResponse(
    String message,
    String status,
    TransaksiInventarisResponse inventaris,
    OtorisasiRequestResponse otorisasiRequest,
    PrintValidasiHeader printValidasi) {

  public static InventarisMutationResponse aktif(
      String message, TransaksiInventarisResponse inventaris, PrintValidasiHeader printValidasi) {
    return new InventarisMutationResponse(
        message, TransaksiAmorStatuses.AKTIF, inventaris, null, printValidasi);
  }

  public static InventarisMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new InventarisMutationResponse(
        message, TransaksiAmorStatuses.MENUNGGU_OTOR, null, request, null);
  }

  public static InventarisMutationResponse selesai(
      String message, TransaksiInventarisResponse inventaris, PrintValidasiHeader printValidasi) {
    return new InventarisMutationResponse(
        message, TransaksiAmorStatuses.SELESAI, inventaris, null, printValidasi);
  }
}
