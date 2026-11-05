package com.motokredit.license;

import java.time.Instant;

public record LicenseTokenClaims(
    int version, Instant notBefore, Instant expiresAt, String nonce, String mid) {}
