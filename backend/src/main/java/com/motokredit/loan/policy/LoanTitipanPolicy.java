package com.motokredit.loan.policy;

import com.motokredit.common.web.ApiException;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import org.springframework.http.HttpStatus;

/**
 * Cabang §13.11 — setelah {@code PAID_OFF}: tolak arus naik saldo titipan; izinkan arus turun.
 */
public final class LoanTitipanPolicy {

  public static final String MSG_PAID_OFF_UANG_MASUK =
      "Kredit PAID_OFF: setoran/uang masuk titipan tidak diizinkan.";

  private LoanTitipanPolicy() {}

  /** Setoran, PB sebagai tujuan, atau channel yang menaikkan titipan. */
  public static void assertUangMasukTitipanDiizinkan(LoanContract loan) {
    if (loan != null && LoanContractStatus.PAID_OFF.equals(loan.getStatus())) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_PAID_OFF_UANG_MASUK);
    }
  }

  /** Penarikan, PB sebagai sumber, biaya/pendapatan channel TITIPAN. */
  public static boolean titipanKeluarDiizinkan(LoanContract loan) {
    if (loan == null) {
      return false;
    }
    String st = loan.getStatus();
    return LoanContractStatus.ACTIVE.equals(st) || LoanContractStatus.PAID_OFF.equals(st);
  }

  public static void assertTitipanKeluarDiizinkan(LoanContract loan) {
    if (!titipanKeluarDiizinkan(loan)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nomor rekening kredit tidak ditemukan atau belum aktif.");
    }
    if (loan.getNomorRekeningKredit() == null || loan.getNomorRekeningKredit().isBlank()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nomor rekening kredit tidak ditemukan atau belum aktif.");
    }
  }

  /** Transaksi yang masih mensyaratkan kontrak ACTIVE (bukan PAID_OFF). */
  public static void assertActiveUntukTransaksi(LoanContract loan) {
    assertUangMasukTitipanDiizinkan(loan);
    if (!LoanContractStatus.ACTIVE.equals(loan.getStatus())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nomor rekening kredit tidak ditemukan atau belum aktif.");
    }
    if (loan.getNomorRekeningKredit() == null || loan.getNomorRekeningKredit().isBlank()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nomor rekening kredit tidak ditemukan atau belum aktif.");
    }
  }
}