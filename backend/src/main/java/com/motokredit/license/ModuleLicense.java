package com.motokredit.license;

import java.time.Instant;
import java.util.List;

/** Lisensi modul yang berlaku untuk satu paket add-on di mesin ini. */
public record ModuleLicense(String paket, List<String> fitur, Instant issuedAt, Instant redeemedAt) {}
