package com.motokredit.pembukuan.persediaan.web.dto;

import com.motokredit.printvalidasi.PrintValidasiHeader;

/**
 * {@code printValidasi} hanya terisi jika peristiwa memposting jurnal dan header berhasil disusun.
 * {@code MENUNGGU_OTOR} dan pengkinian tanpa jurnal selalu {@code null}.
 */
public record PersediaanMutationResponse(
    String message,
    String status,
    TransaksiPersediaanResponse persediaan,
    PrintValidasiHeader printValidasi) {

  public static final String STATUS_POSTED = "POSTED";
  public static final String STATUS_MENUNGGU_OTOR = "MENUNGGU_OTOR";
  public static final String STATUS_TANPA_JURNAL = "TANPA_JURNAL";

  public static PersediaanMutationResponse posted(
      String message, TransaksiPersediaanResponse persediaan, PrintValidasiHeader printValidasi) {
    return new PersediaanMutationResponse(message, STATUS_POSTED, persediaan, printValidasi);
  }

  public static PersediaanMutationResponse menunggu(
      String message, TransaksiPersediaanResponse persediaan) {
    return new PersediaanMutationResponse(message, STATUS_MENUNGGU_OTOR, persediaan, null);
  }

  public static PersediaanMutationResponse tanpaJurnal(
      String message, TransaksiPersediaanResponse persediaan) {
    return new PersediaanMutationResponse(message, STATUS_TANPA_JURNAL, persediaan, null);
  }
}
