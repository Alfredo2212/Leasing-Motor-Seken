package com.motokredit.teller.domain;

/**
 * Kode XX jenis transaksi teller (per varian, lebih granular dari menu).
 * Disimpan di baris transaksi; display penuh (XX+timestamp+ZZ) bisa di-derive dari created_at + id.
 */
public final class TellerTxnCodes {

  public static final String SETORAN_TUNAI = "01";
  public static final String SETORAN_NON_TUNAI = "02";
  public static final String PENARIKAN_TUNAI = "03";
  public static final String PENARIKAN_NON_TUNAI = "04";
  public static final String PEMINDAHBUKUAN = "05";
  public static final String PENDAPATAN_TUNAI = "06";
  public static final String PENDAPATAN_NON_TUNAI = "07";
  public static final String PENDAPATAN_TITIPAN = "08";
  public static final String BIAYA_TUNAI = "09";
  public static final String BIAYA_NON_TUNAI = "10";
  public static final String BIAYA_TITIPAN = "11";
  public static final String REVERSAL_SETORAN = "12";
  public static final String PELUNASAN_DIPERCEPAT = "13";
  public static final String KAS_KASANAH_PENERIMAAN = "14";
  public static final String KAS_KASANAH_PENGEMBALIAN = "15";

  private TellerTxnCodes() {}

  public static String labelOf(String xx) {
    if (xx == null) {
      return "";
    }
    return switch (xx) {
      case SETORAN_TUNAI -> "Setoran Tunai";
      case SETORAN_NON_TUNAI -> "Setoran Non Tunai";
      case PENARIKAN_TUNAI -> "Penarikan Tunai";
      case PENARIKAN_NON_TUNAI -> "Penarikan Non Tunai";
      case PEMINDAHBUKUAN -> "Pemindahbukuan";
      case PENDAPATAN_TUNAI -> "Pendapatan Tunai";
      case PENDAPATAN_NON_TUNAI -> "Pendapatan Non Tunai";
      case PENDAPATAN_TITIPAN -> "Pendapatan via Titipan";
      case BIAYA_TUNAI -> "Biaya Tunai";
      case BIAYA_NON_TUNAI -> "Biaya Non Tunai";
      case BIAYA_TITIPAN -> "Biaya via Titipan";
      case REVERSAL_SETORAN -> "Reversal Setoran";
      case PELUNASAN_DIPERCEPAT -> "Pelunasan Dipercepat";
      case KAS_KASANAH_PENERIMAAN -> "Penerimaan Kas Kasanah";
      case KAS_KASANAH_PENGEMBALIAN -> "Pengembalian Kas Kasanah";
      default -> xx;
    };
  }
}
