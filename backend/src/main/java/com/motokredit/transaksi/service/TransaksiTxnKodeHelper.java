package com.motokredit.transaksi.service;

import com.motokredit.common.web.ApiException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Predicate;
import org.springframework.http.HttpStatus;

/**
 * Format/parse kode transaksi teller: {@code XX + HHMMSSDDMMYY + ZZ} (16 digit), timezone
 * Asia/Jakarta.
 */
public final class TransaksiTxnKodeHelper {

  public static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");
  public static final int KODE_LENGTH = 16;

  private static final DateTimeFormatter MIDDLE = DateTimeFormatter.ofPattern("HHmmssddMMyy");

  private TransaksiTxnKodeHelper() {}

  public static String format(String txnCode, Instant createdAt, int zz) {
    if (txnCode == null || txnCode.length() != 2) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode jenis transaksi (XX) tidak valid.");
    }
    if (createdAt == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Waktu transaksi wajib untuk kode.");
    }
    ZonedDateTime z = createdAt.atZone(ZONE);
    String middle = z.format(MIDDLE);
    String zzPart = String.format("%02d", Math.floorMod(zz, 100));
    return txnCode + middle + zzPart;
  }

  /** Generate unik: ZZ dari id, bump jika bentrok UNIQUE. */
  public static String assignUnique(
      String txnCode, Instant createdAt, long id, Predicate<String> kodeExists) {
    for (int i = 0; i < 100; i++) {
      String kode = format(txnCode, createdAt, Math.floorMod(id + i, 100));
      if (!kodeExists.test(kode)) {
        return kode;
      }
    }
    throw new ApiException(
        HttpStatus.CONFLICT, "Gagal membuat kode transaksi unik. Coba lagi beberapa saat.");
  }

  public static Parsed parse(String kode) {
    if (kode == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kode transaksi wajib diisi.");
    }
    String trimmed = kode.trim();
    if (!trimmed.matches("\\d{" + KODE_LENGTH + "}")) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Format kode transaksi tidak valid. Harus 16 digit (XX + HHMMSSDDMMYY + ZZ).");
    }
    String xx = trimmed.substring(0, 2);
    String middle = trimmed.substring(2, 14);
    String zz = trimmed.substring(14, 16);
    return new Parsed(trimmed, xx, middle, zz);
  }

  public record Parsed(String full, String xx, String middle, String zz) {}
}
