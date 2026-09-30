package com.motokredit.master.teller.domain;

import java.util.List;
import java.util.Set;

/**
 * Mapping Master Teller per user (kecuali Titipan Nasabah = global).
 * Non Tunai: sisi bank = induk L4 (anak dipilih di transaksi).
 * Pendapatan/Biaya: satu sisi di master (kecuali varian titipan — ambil global).
 * Sisi titipan Setoran/Penarikan diambil dari Master Titipan Nasabah global.
 */
public final class MasterTellerMappingCodes {

  public static final String SETORAN_TUNAI = "SETORAN_TUNAI";
  public static final String SETORAN_NON_TUNAI = "SETORAN_NON_TUNAI";
  public static final String PENARIKAN_TUNAI = "PENARIKAN_TUNAI";
  public static final String PENARIKAN_NON_TUNAI = "PENARIKAN_NON_TUNAI";
  public static final String KAS_KASANAH = "KAS_KASANAH";

  public static final String PENDAPATAN_TUNAI = "PENDAPATAN_TUNAI";
  public static final String PENDAPATAN_NON_TUNAI = "PENDAPATAN_NON_TUNAI";
  public static final String PENDAPATAN_DEBET_TITIPAN = "PENDAPATAN_DEBET_TITIPAN";

  public static final String BIAYA_TUNAI = "BIAYA_TUNAI";
  public static final String BIAYA_NON_TUNAI = "BIAYA_NON_TUNAI";
  public static final String BIAYA_KREDIT_TITIPAN = "BIAYA_KREDIT_TITIPAN";

  /** Mapping per-user yang di-ensure di {@code master_teller_coa_maps}. */
  public static final List<String> ALL =
      List.of(
          SETORAN_TUNAI,
          SETORAN_NON_TUNAI,
          PENARIKAN_TUNAI,
          PENARIKAN_NON_TUNAI,
          KAS_KASANAH,
          PENDAPATAN_TUNAI,
          PENDAPATAN_NON_TUNAI,
          PENDAPATAN_DEBET_TITIPAN,
          BIAYA_TUNAI,
          BIAYA_NON_TUNAI,
          BIAYA_KREDIT_TITIPAN);

  /** Sisi Debet boleh induk L4 (bank). */
  public static final Set<String> DEBIT_ALLOWS_PARENT =
      Set.of(SETORAN_NON_TUNAI, PENDAPATAN_NON_TUNAI);

  /** Sisi Kredit boleh induk L4 (bank). */
  public static final Set<String> CREDIT_ALLOWS_PARENT =
      Set.of(PENARIKAN_NON_TUNAI, BIAYA_NON_TUNAI);

  /** Mapping yang wajib isi Debet di master. */
  public static final Set<String> DEBIT_REQUIRED =
      Set.of(
          SETORAN_TUNAI,
          SETORAN_NON_TUNAI,
          KAS_KASANAH,
          PENDAPATAN_TUNAI,
          PENDAPATAN_NON_TUNAI);

  /** Mapping yang wajib isi Kredit di master. */
  public static final Set<String> CREDIT_REQUIRED =
      Set.of(PENARIKAN_TUNAI, PENARIKAN_NON_TUNAI, BIAYA_TUNAI, BIAYA_NON_TUNAI);

  /** Sisi Debet di UI menunjuk Titipan Nasabah global (bukan diisi di baris ini). */
  public static final Set<String> DEBIT_USES_GLOBAL_TITIPAN =
      Set.of(PENARIKAN_TUNAI, PENARIKAN_NON_TUNAI, PENDAPATAN_DEBET_TITIPAN);

  /** Sisi Kredit di UI menunjuk Titipan Nasabah global. */
  public static final Set<String> CREDIT_USES_GLOBAL_TITIPAN =
      Set.of(SETORAN_TUNAI, SETORAN_NON_TUNAI, BIAYA_KREDIT_TITIPAN);

  private MasterTellerMappingCodes() {}

  public static String forSetoranMetode(String metode) {
    if ("TUNAI".equals(metode)) {
      return SETORAN_TUNAI;
    }
    if ("TRANSFER".equals(metode) || "NON_TUNAI".equals(metode)) {
      return SETORAN_NON_TUNAI;
    }
    throw new IllegalArgumentException("Metode setoran tidak valid: " + metode);
  }

  public static String labelOf(String code) {
    return switch (code) {
      case SETORAN_TUNAI -> "Setoran Tunai";
      case SETORAN_NON_TUNAI -> "Setoran Non Tunai";
      case PENARIKAN_TUNAI -> "Penarikan Tunai";
      case PENARIKAN_NON_TUNAI -> "Penarikan Non Tunai";
      case KAS_KASANAH -> "Kas Kasanah";
      case PENDAPATAN_TUNAI -> "Pendapatan Tunai";
      case PENDAPATAN_NON_TUNAI -> "Pendapatan Non Tunai";
      case PENDAPATAN_DEBET_TITIPAN -> "Pendebetan Titipan Nasabah";
      case BIAYA_TUNAI -> "Biaya Tunai";
      case BIAYA_NON_TUNAI -> "Biaya Non Tunai";
      case BIAYA_KREDIT_TITIPAN -> "Pengkreditan Titipan Nasabah";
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

  public static boolean debitUsesGlobalTitipan(String code) {
    return DEBIT_USES_GLOBAL_TITIPAN.contains(code);
  }

  public static boolean creditUsesGlobalTitipan(String code) {
    return CREDIT_USES_GLOBAL_TITIPAN.contains(code);
  }

  /** Lengkap bila semua sisi yang wajib untuk kode ini sudah terisi. */
  public static boolean isLengkap(String code, Long coaDebitId, Long coaCreditId) {
    if (debitRequired(code) && coaDebitId == null) {
      return false;
    }
    if (creditRequired(code) && coaCreditId == null) {
      return false;
    }
    return true;
  }
}
