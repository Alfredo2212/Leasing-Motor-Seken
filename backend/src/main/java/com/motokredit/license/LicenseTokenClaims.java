package com.motokredit.license;

import java.time.Instant;
import java.util.List;

/**
 * Klaim token lisensi v2. {@code kind} default {@link LicenseKind#CORE} bila field absen (token
 * lama). {@code seat} hanya untuk BRANCH (nullable). {@code paket} dan {@code fitur} hanya untuk
 * MODULE.
 */
public record LicenseTokenClaims(
    int version,
    Instant notBefore,
    Instant expiresAt,
    String nonce,
    String mid,
    LicenseKind kind,
    Integer seat,
    String paket,
    List<String> fitur) {

  public LicenseTokenClaims {
    if (kind == null) {
      kind = LicenseKind.CORE;
    }
    fitur = fitur == null ? List.of() : List.copyOf(fitur);
  }

  public LicenseTokenClaims(
      int version,
      Instant notBefore,
      Instant expiresAt,
      String nonce,
      String mid,
      LicenseKind kind,
      Integer seat) {
    this(version, notBefore, expiresAt, nonce, mid, kind, seat, null, List.of());
  }
}
