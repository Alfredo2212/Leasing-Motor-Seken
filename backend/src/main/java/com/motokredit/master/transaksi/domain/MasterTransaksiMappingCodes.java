package com.motokredit.master.transaksi.domain;

import java.util.List;
import java.util.Set;

/**
 * Mapping Master Transaksi per user (kecuali Titipan Nasabah = global).
 * Tunai (setoran/penarikan/pendapatan/biaya) memakai Kas Teller per user.
 * Non Tunai: satu induk L2–L4 bank bersama (leaf L5 turunan dipilih di transaksi).
 * Kredit/Debet titipan = Titipan Nasabah global.
 */
public final class MasterTransaksiMappingCodes {

  /** Induk L2–L4 bank bersama — dipakai Setoran / Penarikan / Pendapatan / Biaya Non Tunai. */
  public static final String NON_TUNAI = "NON_TUNAI";

  public static final String KAS_KASANAH = "KAS_KASANAH";
  public static final String KAS_TELLER = "KAS_TELLER";

  public static final List<String> ALL = List.of(KAS_KASANAH, KAS_TELLER, NON_TUNAI);

  /** Sisi yang menyimpan induk L2–L4 bank (NON_TUNAI) atau leaf kas. */
  public static final Set<String> DEBIT_ALLOWS_PARENT = Set.of(NON_TUNAI);

  public static final Set<String> CREDIT_ALLOWS_PARENT = Set.of();

  /** Debet leaf / induk Non Tunai wajib di master. */
  public static final Set<String> DEBIT_REQUIRED = Set.of(KAS_KASANAH, KAS_TELLER, NON_TUNAI);

  /** Kredit induk wajib di master — tidak dipakai setelah Non Tunai digabung. */
  public static final Set<String> CREDIT_REQUIRED = Set.of();

  public static final Set<String> DEBIT_USES_GLOBAL_TITIPAN = Set.of();

  public static final Set<String> CREDIT_USES_GLOBAL_TITIPAN = Set.of();

  private MasterTransaksiMappingCodes() {}

  public static String labelOf(String code) {
    return switch (code) {
      case NON_TUNAI -> "Non Tunai (Bank)";
      case KAS_KASANAH -> "Kas Kasanah";
      case KAS_TELLER -> "Kas Teller";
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

  public static boolean isLengkap(String code, Long coaDebitId, Long coaCreditId) {
    if (debitRequired(code) && coaDebitId == null) {
      return false;
    }
    if (creditRequired(code) && coaCreditId == null) {
      return false;
    }
    return true;
  }

  /** Normalisasi metode setoran/penarikan: TUNAI | NON_TUNAI (alias TRANSFER). */
  public static String normalizeChannelMetode(String metode) {
    if (metode == null || metode.isBlank()) {
      throw new IllegalArgumentException("Metode pembayaran wajib dipilih.");
    }
    String m = metode.trim().toUpperCase();
    if ("TUNAI".equals(m)) {
      return "TUNAI";
    }
    if ("NON_TUNAI".equals(m) || "TRANSFER".equals(m)) {
      return "NON_TUNAI";
    }
    throw new IllegalArgumentException("Metode pembayaran harus TUNAI atau NON_TUNAI.");
  }
}
