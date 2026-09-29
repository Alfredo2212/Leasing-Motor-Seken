package com.motokredit.master.teller.domain;

import java.util.List;
import java.util.Set;

/**
 * Mapping Master Teller.
 * Transfer: sisi bank = induk L4 (anak dipilih di transaksi); sisi lawan = leaf.
 * Pelunasan COA pindah ke Produk (bukan per user teller).
 */
public final class MasterTellerMappingCodes {

  public static final String SETORAN_TUNAI = "SETORAN_TUNAI";
  public static final String SETORAN_TRANSFER = "SETORAN_TRANSFER";
  public static final String PENARIKAN_TUNAI = "PENARIKAN_TUNAI";
  public static final String PENARIKAN_TRANSFER = "PENARIKAN_TRANSFER";
  public static final String PEMINDAHBUKUAN = "PEMINDAHBUKUAN";

  public static final List<String> ALL =
      List.of(
          SETORAN_TUNAI,
          SETORAN_TRANSFER,
          PENARIKAN_TUNAI,
          PENARIKAN_TRANSFER,
          PEMINDAHBUKUAN);

  /** Sisi Debet boleh induk L4 (bank). */
  public static final Set<String> DEBIT_ALLOWS_PARENT = Set.of(SETORAN_TRANSFER);

  /** Sisi Kredit boleh induk L4 (bank). */
  public static final Set<String> CREDIT_ALLOWS_PARENT = Set.of(PENARIKAN_TRANSFER);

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
      default -> code;
    };
  }

  public static boolean debitAllowsParent(String code) {
    return DEBIT_ALLOWS_PARENT.contains(code);
  }

  public static boolean creditAllowsParent(String code) {
    return CREDIT_ALLOWS_PARENT.contains(code);
  }
}
