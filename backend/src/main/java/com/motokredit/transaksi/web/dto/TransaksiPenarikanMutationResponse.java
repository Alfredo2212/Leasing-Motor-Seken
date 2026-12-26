package com.motokredit.transaksi.web.dto;

import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.printvalidasi.PrintValidasiHeader;

/**
 * {@code status}: {@code POSTED} (saldo turun) atau {@code MENUNGGU_OTOR} (belum withdrawal).
 * {@code withdrawal} null jika masih menunggu otor. {@code printValidasi} hanya terisi jika POSTED
 * dan header berhasil disusun.
 */
public record TransaksiPenarikanMutationResponse(
    String message,
    String status,
    TransaksiWithdrawalResponse withdrawal,
    OtorisasiRequestResponse otorisasiRequest,
    PrintValidasiHeader printValidasi) {

  public static TransaksiPenarikanMutationResponse posted(
      String message, TransaksiWithdrawalResponse withdrawal) {
    return posted(message, withdrawal, null);
  }

  public static TransaksiPenarikanMutationResponse posted(
      String message, TransaksiWithdrawalResponse withdrawal, PrintValidasiHeader printValidasi) {
    return new TransaksiPenarikanMutationResponse(message, "POSTED", withdrawal, null, printValidasi);
  }

  public static TransaksiPenarikanMutationResponse menunggu(
      String message, OtorisasiRequestResponse request) {
    return new TransaksiPenarikanMutationResponse(message, "MENUNGGU_OTOR", null, request, null);
  }
}
