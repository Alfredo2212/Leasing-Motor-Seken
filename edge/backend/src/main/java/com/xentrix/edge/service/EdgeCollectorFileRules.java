package com.xentrix.edge.service;

import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Foto feedback Collector: JPEG, hard max 100 KB. */
public final class EdgeCollectorFileRules {

  public static final int MAX_BYTES = 100 * 1024;

  public static final String MSG_OVERSIZE =
      "Foto feedback maksimal 100 KB setelah dikecilkan. Kurangi resolusi atau pilih foto lain.";
  public static final String MSG_HEIC =
      "Format HEIC tidak bisa dipakai. Ambil foto dari kamera atau ubah ke JPG.";
  public static final String MSG_NOT_IMAGE =
      "Hanya foto JPEG yang diterima. PDF dan video ditolak.";
  public static final String MSG_EMPTY = "File foto kosong.";

  private EdgeCollectorFileRules() {}

  public static void assertAcceptable(String originalName, String contentType, byte[] data) {
    if (isHeic(originalName, contentType)) {
      throw bad(MSG_HEIC);
    }
    if (isRejectedKind(originalName, contentType)) {
      throw bad(MSG_NOT_IMAGE);
    }
    if (data == null || data.length == 0) {
      throw bad(MSG_EMPTY);
    }
    if (data.length > MAX_BYTES) {
      throw bad(MSG_OVERSIZE);
    }
    if (!isJpeg(data)) {
      throw bad(MSG_NOT_IMAGE);
    }
  }

  public static boolean isJpeg(byte[] data) {
    return data != null
        && data.length >= 3
        && (data[0] & 0xFF) == 0xFF
        && (data[1] & 0xFF) == 0xD8
        && (data[2] & 0xFF) == 0xFF;
  }

  static boolean isHeic(String originalName, String contentType) {
    String name = lower(originalName);
    String type = lower(contentType);
    return name.endsWith(".heic")
        || name.endsWith(".heif")
        || type.contains("heic")
        || type.contains("heif");
  }

  static boolean isRejectedKind(String originalName, String contentType) {
    String name = lower(originalName);
    String type = lower(contentType);
    return name.endsWith(".pdf")
        || name.endsWith(".mp4")
        || name.endsWith(".mov")
        || name.endsWith(".webm")
        || name.endsWith(".avi")
        || type.contains("pdf")
        || type.startsWith("video/");
  }

  private static String lower(String value) {
    return value == null ? "" : value.toLowerCase(Locale.ROOT);
  }

  private static ResponseStatusException bad(String message) {
    return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
  }
}
