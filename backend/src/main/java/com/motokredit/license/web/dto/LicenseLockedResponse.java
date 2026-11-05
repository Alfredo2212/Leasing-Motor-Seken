package com.motokredit.license.web.dto;

/** Body 403 saat fase LOCKED. Dipakai login dan filter sesi. */
public record LicenseLockedResponse(String code, String message) {

  public static final String CODE = "LICENSE_LOCKED";

  public static final String MESSAGE =
      "Masa uji coba berakhir. Masukkan kode lisensi untuk membuka aplikasi.";

  public static LicenseLockedResponse of() {
    return new LicenseLockedResponse(CODE, MESSAGE);
  }
}
