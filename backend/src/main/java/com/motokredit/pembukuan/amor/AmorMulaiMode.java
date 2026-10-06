package com.motokredit.pembukuan.amor;

import com.motokredit.common.web.ApiException;
import org.springframework.http.HttpStatus;

/** Basis bulan pertama JT amortisasi flat — selalu akhir bulan. */
public enum AmorMulaiMode {
  /** JT pertama = akhir bulan bisnis sistem saat ini (meski hari ini sudah akhir bulan). */
  AKHIR_BULAN_INI,
  /** JT pertama = akhir bulan berikutnya. */
  AKHIR_BULAN_BERIKUTNYA;

  public static AmorMulaiMode fromCode(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Amor mulai wajib dipilih.");
    }
    try {
      return AmorMulaiMode.valueOf(raw.trim().toUpperCase());
    } catch (IllegalArgumentException ex) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Amor mulai tidak valid. Pilih AKHIR_BULAN_INI atau AKHIR_BULAN_BERIKUTNYA.");
    }
  }
}
