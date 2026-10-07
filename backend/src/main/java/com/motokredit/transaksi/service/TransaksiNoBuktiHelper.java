package com.motokredit.transaksi.service;

import com.motokredit.accounting.domain.JournalEventTypes;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.Locale;

/**
 * No. Transaksi tampilan di pelaporan: pakai {@code kodeTransaksi} bila ada; else slug jenis +
 * stempel {@code mmHHddMMyy} (Asia/Jakarta). Selaras jurnal, buku besar, dan mutasi nasabah.
 *
 * <p>Field API historis tetap bernama {@code noBukti} / {@code kodeTransaksi}; label UI =
 * {@code No. Transaksi}.
 */
public final class TransaksiNoBuktiHelper {

  private TransaksiNoBuktiHelper() {}

  /**
   * Resolve No. Transaksi: {@code kodeTransaksi} bila ada; else {@code <jenisSlug>mmHHddMMyy}
   * (Asia/Jakarta, tanpa norek).
   */
  public static String resolveNoBukti(String kodeTransaksi, String jenis, Instant waktu) {
    if (notBlank(kodeTransaksi)) {
      return kodeTransaksi.trim();
    }
    return fallbackNoBukti(jenisSlug(jenis), waktu);
  }

  public static String fallbackNoBukti(String jenisSlug, Instant waktu) {
    Instant at = waktu != null ? waktu : Instant.EPOCH;
    ZonedDateTime z = at.atZone(TransaksiTxnKodeHelper.ZONE);
    String stamp =
        String.format(
            "%02d%02d%02d%02d%02d",
            z.getMinute(),
            z.getHour(),
            z.getDayOfMonth(),
            z.getMonthValue(),
            z.getYear() % 100);
    return jenisSlug + stamp;
  }

  /** Slug jenis untuk fallback No. Transaksi (huruf kapital, tanpa spasi/underscore/norek). */
  public static String jenisSlug(String jenis) {
    if (!notBlank(jenis)) {
      return "TRANSAKSI";
    }
    return switch (jenis.trim()) {
      case JournalEventTypes.LOAN_DISBURSED, JournalEventTypes.SRC_LOAN_ACTIVATION -> "DROPKREDIT";
      case JournalEventTypes.LOAN_FEE_PAIR1 -> "BIAYADROP";
      case JournalEventTypes.TRANSAKSI_DEPOSIT, JournalEventTypes.TRANSAKSI_DEPOSIT_REVERSED ->
          "TRANSAKSISETORAN";
      case JournalEventTypes.TRANSAKSI_WITHDRAWAL -> "TRANSAKSIPENARIKAN";
      case JournalEventTypes.TRANSAKSI_TRANSFER, "TRANSFER_MASUK" -> "TRANSAKSIPEMINDAHBUKUAN";
      case "TRANSFER_MASUK_REVERSAL" -> "REVERSALPEMINDAHBUKUAN";
      case JournalEventTypes.TRANSAKSI_INCOME -> "TRANSAKSIPENDAPATAN";
      case JournalEventTypes.TRANSAKSI_EXPENSE -> "TRANSAKSIBIAYA";
      case JournalEventTypes.TRANSAKSI_REVERSAL -> "REVERSAL";
      case JournalEventTypes.TRANSAKSI_KAS_KASANAH -> "TRANSAKSIKASKASANAH";
      case JournalEventTypes.TRANSAKSI_LEDGER_LOKAL -> "TRANSAKSILEDGERLOKAL";
      case JournalEventTypes.EARLY_PAYOFF_POKOK,
          JournalEventTypes.EARLY_PAYOFF_BUNGA,
          JournalEventTypes.EARLY_PAYOFF_PENALTY,
          JournalEventTypes.EARLY_PAYOFF_DENDA,
          JournalEventTypes.SRC_EARLY_PAYOFF -> "PELUNASAN";
      case "AUTO_DEBET_POKOK" -> "AUTODEBETPOKOK";
      case "AUTO_DEBET_BUNGA" -> "AUTODEBETBUNGA";
      case "AUTO_DEBET_DENDA" -> "AUTODEBETDENDA";
      default -> jenis.trim().replace("_", "").toUpperCase(Locale.ROOT);
    };
  }

  private static boolean notBlank(String s) {
    return s != null && !s.isBlank();
  }
}
