package com.xentrix.hq.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Normalisasi kode permintaan (MID) — selaras CLI / CORE LicenseRequestCode. */
public final class HqMidCodes {

  public static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

  private HqMidCodes() {}

  public static String canonicalize(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Kode permintaan (MID) wajib diisi.");
    }
    String compact =
        raw.toUpperCase()
            .replace(" ", "")
            .replace("\t", "")
            .replace("-", "");
    if (compact.length() != 25) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Kode permintaan tidak valid. Gunakan 25 karakter (dengan atau tanpa tanda minus).");
    }
    for (int i = 0; i < compact.length(); i++) {
      if (ALPHABET.indexOf(compact.charAt(i)) < 0) {
        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST, "Kode permintaan mengandung karakter tidak valid.");
      }
    }
    return compact;
  }
}
