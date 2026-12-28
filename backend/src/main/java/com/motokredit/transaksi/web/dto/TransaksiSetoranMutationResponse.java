package com.motokredit.transaksi.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.printvalidasi.PrintValidasiHeader;

/**
 * {@code status}: {@code POSTED} (saldo naik) atau {@code MENUNGGU_OTOR} (belum deposit).
 * {@code deposit} null jika masih menunggu otor. {@code printValidasi} hanya terisi jika POSTED
 * dan header berhasil disusun.
 */
public record TransaksiSetoranMutationResponse(
    String message,
    String status,
    TransaksiDepositResponse deposit,
    OtorisasiRequestResponse otorisasiRequest,
    PrintValidasiHeader printValidasi) {

  public static TransaksiSetoranMutationResponse posted(
      String message, TransaksiDepositResponse deposit) {
    return posted(message, deposit, null);
  }

  public static TransaksiSetoranMutationResponse posted(
      String message, TransaksiDepositResponse deposit, PrintValidasiHeader printValidasi) {
    return new TransaksiSetoranMutationResponse(message, "POSTED", deposit, null, printValidasi);
  }

  public static TransaksiSetoranMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TransaksiSetoranMutationResponse(message, "MENUNGGU_OTOR", null, request, null);
  }
}
