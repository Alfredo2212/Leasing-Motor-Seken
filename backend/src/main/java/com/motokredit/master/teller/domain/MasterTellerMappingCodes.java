package com.motokredit.master.teller.domain;

import java.util.List;
import java.util.Set;

/**
 * Mapping Master Teller.
 * Transfer: sisi bank = induk L4 (anak dipilih di transaksi); sisi lawan = leaf.
 * Biaya: hanya satu sisi diisi di master; sisi lawan dipilih di transaksi Teller.
 * Pelunasan COA pindah ke Produk (bukan per user teller).
 */
public final class MasterTellerMappingCodes {

  public static final String SETORAN_TUNAI = "SETORAN_TUNAI";
  public static final String SETORAN_TRANSFER = "SETORAN_TRANSFER";
  public static final String PENARIKAN_TUNAI = "PENARIKAN_TUNAI";
  public static final String PENARIKAN_TRANSFER = "PENARIKAN_TRANSFER";
  public static final String PEMINDAHBUKUAN = "PEMINDAHBUKUAN";

  public static final String BIAYA_TUNAI_PENERIMAAN = "BIAYA_TUNAI_PENERIMAAN";
  public static final String BIAYA_TUNAI_PENGELUARAN = "BIAYA_TUNAI_PENGELUARAN";
  public static final String BIAYA_NON_TUNAI_PENERIMAAN = "BIAYA_NON_TUNAI_PENERIMAAN";
  public static final String BIAYA_NON_TUNAI_PENGELUARAN = "BIAYA_NON_TUNAI_PENGELUARAN";
  public static final String BIAYA_NON_TUNAI_DEBET_TITIPAN = "BIAYA_NON_TUNAI_DEBET_TITIPAN";
  public static final String BIAYA_NON_TUNAI_KREDIT_TITIPAN = "BIAYA_NON_TUNAI_KREDIT_TITIPAN";

  public static final List<String> ALL =
      List.of(
          SETORAN_TUNAI,
          SETORAN_TRANSFER,
          PENARIKAN_TUNAI,
          PENARIKAN_TRANSFER,
          PEMINDAHBUKUAN,
          BIAYA_TUNAI_PENERIMAAN,
          BIAYA_TUNAI_PENGELUARAN,
          BIAYA_NON_TUNAI_PENERIMAAN,
          BIAYA_NON_TUNAI_PENGELUARAN,
          BIAYA_NON_TUNAI_DEBET_TITIPAN,
          BIAYA_NON_TUNAI_KREDIT_TITIPAN);

  /** Sisi Debet boleh induk L4 (bank). */
  public static final Set<String> DEBIT_ALLOWS_PARENT =
      Set.of(SETORAN_TRANSFER, BIAYA_NON_TUNAI_PENERIMAAN);

  /** Sisi Kredit boleh induk L4 (bank). */
  public static final Set<String> CREDIT_ALLOWS_PARENT =
      Set.of(PENARIKAN_TRANSFER, BIAYA_NON_TUNAI_PENGELUARAN);

  /** Mapping yang wajib isi Debet di master. */
  public static final Set<String> DEBIT_REQUIRED =
      Set.of(
          SETORAN_TUNAI,
          SETORAN_TRANSFER,
          PENARIKAN_TUNAI,
          PENARIKAN_TRANSFER,
          PEMINDAHBUKUAN,
          BIAYA_TUNAI_PENERIMAAN,
          BIAYA_NON_TUNAI_PENERIMAAN,
          BIAYA_NON_TUNAI_DEBET_TITIPAN);

  /** Mapping yang wajib isi Kredit di master. */
  public static final Set<String> CREDIT_REQUIRED =
      Set.of(
          SETORAN_TUNAI,
          SETORAN_TRANSFER,
          PENARIKAN_TUNAI,
          PENARIKAN_TRANSFER,
          PEMINDAHBUKUAN,
          BIAYA_TUNAI_PENGELUARAN,
          BIAYA_NON_TUNAI_PENGELUARAN,
          BIAYA_NON_TUNAI_KREDIT_TITIPAN);

  private MasterTellerMappingCodes() {}

  public static String forSetoranMetode(String metode) {
    if ("TUNAI".equals(metode)) {
      return SETORAN_TUNAI;
    }
    if ("TRANSFER".equals(metode)) {
      return SETORAN_TRANSFER;
    }
    throw new IllegalArgumentException("Metode setoran tidak valid: " + metode);
  }

  public static String labelOf(String code) {
    return switch (code) {
      case SETORAN_TUNAI -> "Setoran Tunai";
      case SETORAN_TRANSFER -> "Setoran Transfer";
      case PENARIKAN_TUNAI -> "Penarikan Tunai";
      case PENARIKAN_TRANSFER -> "Penarikan Transfer";
      case PEMINDAHBUKUAN -> "Pemindahbukuan";
      case BIAYA_TUNAI_PENERIMAAN -> "Penerimaan Biaya Tunai";
      case BIAYA_TUNAI_PENGELUARAN -> "Pengeluaran Biaya Tunai";
      case BIAYA_NON_TUNAI_PENERIMAAN -> "Penerimaan Biaya Non Tunai";
      case BIAYA_NON_TUNAI_PENGELUARAN -> "Pengeluaran Biaya Non Tunai";
      case BIAYA_NON_TUNAI_DEBET_TITIPAN -> "Pendebetan Biaya dari Titipan Nasabah";
      case BIAYA_NON_TUNAI_KREDIT_TITIPAN -> "Pengkreditan Biaya dari Titipan Nasabah";
      default -> code;
    };
  }

  public static boolean debitAllowsParent(String code) {
    return DEBIT_ALLOWS_PARENT.contains(code);
  }

  public static boolean creditAllowsParent(String code) {
    return CREDIT_ALLOWS_PARENT.contains(code);
  }

  public static boolean debitRequired(String code) {
    return DEBIT_REQUIRED.contains(code);
  }

  public static boolean creditRequired(String code) {
    return CREDIT_REQUIRED.contains(code);
  }

  /** Lengkap bila semua sisi yang wajib untuk kode ini sudah terisi. */
  public static boolean isLengkap(String code, Long coaDebitId, Long coaCreditId) {
    if (debitRequired(code) && coaDebitId == null) {
      return false;
    }
    if (creditRequired(code) && coaCreditId == null) {
      return false;
    }
    return debitRequired(code) || creditRequired(code);
  }
}
