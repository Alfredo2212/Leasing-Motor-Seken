package com.motokredit.license;

import java.time.Instant;

/**
 * Klaim token lisensi v2. {@code kind} default {@link LicenseKind#CORE} bila field absen (token
 * lama). {@code seat} hanya untuk BRANCH (nullable).
 */
public record LicenseTokenClaims(
    int version,
    Instant notBefore,
    Instant expiresAt,
    String nonce,
    String mid,
    LicenseKind kind,
    Integer seat) {

  public LicenseTokenClaims {
    if (kind == null) {
      kind = LicenseKind.CORE;
    }
  }
}
