package com.motokredit.master.transaksi.domain;

import java.util.List;
import java.util.Set;

/**
 * Mapping Master Transaksi per user (Kas Teller) + global (Titipan Nasabah, Non Tunai 3 induk).
 * Kas Kasanah tidak lagi dipilih per user — runtime memakai leaf COA yang dicentang Khasanah.
 * Tunai (setoran/penarikan/pendapatan/biaya) memakai Kas Teller per user.
 * Non Tunai: tiga induk L2–L4 global (Tabungan / Giro / Deposito); leaf L5 dipilih di transaksi.
 */
public final class MasterTransaksiMappingCodes {

  /** Induk L2–L4 bank global — Tabungan. */
  public static final String NON_TUNAI_TABUNGAN = "NON_TUNAI_TABUNGAN";

  /** Induk L2–L4 bank global — Giro. */
  public static final String NON_TUNAI_GIRO = "NON_TUNAI_GIRO";

  /** Induk L2–L4 bank global — Deposito. */
  public static final String NON_TUNAI_DEPOSITO = "NON_TUNAI_DEPOSITO";

  public static final List<String> NON_TUNAI_GLOBAL =
      List.of(NON_TUNAI_TABUNGAN, NON_TUNAI_GIRO, NON_TUNAI_DEPOSITO);

  public static final String KAS_KASANAH = "KAS_KASANAH";
  public static final String KAS_TELLER = "KAS_TELLER";

  /**
   * Mapping per-user di {@code master_transaksi_coa_maps}. Baris {@code KAS_KASANAH} tetap ada
   * untuk kompatibilitas klien lama; runtime mengabaikannya.
   */
  public static final List<String> ALL = List.of(KAS_KASANAH, KAS_TELLER);

  public static final Set<String> DEBIT_ALLOWS_PARENT = Set.of();

  public static final Set<String> CREDIT_ALLOWS_PARENT = Set.of();

  public static final Set<String> DEBIT_REQUIRED = Set.of(KAS_KASANAH, KAS_TELLER);

  public static final Set<String> CREDIT_REQUIRED = Set.of();

  public static final Set<String> DEBIT_USES_GLOBAL_TITIPAN = Set.of();

  public static final Set<String> CREDIT_USES_GLOBAL_TITIPAN = Set.of();

  private MasterTransaksiMappingCodes() {}

  public static String labelOf(String code) {
    return switch (code) {
      case NON_TUNAI_TABUNGAN -> "Non Tunai — Tabungan";
      case NON_TUNAI_GIRO -> "Non Tunai — Giro";
      case NON_TUNAI_DEPOSITO -> "Non Tunai — Deposito";
      case KAS_KASANAH -> "Kas Kasanah";
      case KAS_TELLER -> "Kas Teller";
      default -> code;
    };
  }

  public static boolean isNonTunaiGlobalCode(String code) {
    return NON_TUNAI_GLOBAL.contains(code);
  }

  /** Lengkap hanya jika ketiga induk global terisi. */
  public static boolean isNonTunaiLengkap(Long tabunganCoaId, Long giroCoaId, Long depositoCoaId) {
    return tabunganCoaId != null && giroCoaId != null && depositoCoaId != null;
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
