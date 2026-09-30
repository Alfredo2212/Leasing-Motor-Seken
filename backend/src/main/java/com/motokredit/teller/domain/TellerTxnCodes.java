package com.motokredit.teller.domain;

/**
 * Kode XX jenis transaksi teller (per varian). Display penuh =
 * {@code XX + HHMMSSDDMMYY + ZZ} (lihat {@link com.motokredit.teller.service.TellerTxnKodeHelper}).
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
  public static final String KAS_KASANAH_PENERIMAAN = "12";
  public static final String KAS_KASANAH_PENGEMBALIAN = "13";
  /** Bukti reversal (tidak bisa di-reversal lagi). */
  public static final String REVERSAL = "14";

  /**
   * @deprecated Tidak dipakai di teller; pelunasan dipindah keluar scope teller. Slot bebas.
   */
  @Deprecated
  public static final String PELUNASAN_DIPERCEPAT_UNUSED = "15";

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
      case KAS_KASANAH_PENERIMAAN -> "Penerimaan Kas Kasanah";
      case KAS_KASANAH_PENGEMBALIAN -> "Pengembalian Kas Kasanah";
      case REVERSAL -> "Reversal";
      default -> xx;
    };
  }

  /** XX sumber yang boleh di-reversal (01–13). */
  public static boolean isReversibleSource(String xx) {
    if (xx == null || xx.length() != 2) {
      return false;
    }
    return switch (xx) {
      case SETORAN_TUNAI,
          SETORAN_NON_TUNAI,
          PENARIKAN_TUNAI,
          PENARIKAN_NON_TUNAI,
          PEMINDAHBUKUAN,
          PENDAPATAN_TUNAI,
          PENDAPATAN_NON_TUNAI,
          PENDAPATAN_TITIPAN,
          BIAYA_TUNAI,
          BIAYA_NON_TUNAI,
          BIAYA_TITIPAN,
          KAS_KASANAH_PENERIMAAN,
          KAS_KASANAH_PENGEMBALIAN -> true;
      default -> false;
    };
  }
}
