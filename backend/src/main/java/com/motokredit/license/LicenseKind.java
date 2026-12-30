package com.motokredit.license;

/** Jenis lisensi signed claim {@code kind} (HQ §2.1). */
public enum LicenseKind {
  CORE,
  EDGE,
  BRANCH,
  /** Lisensi paket add-on. */
  MODULE;

  public static LicenseKind parseOrDefault(String raw) {
    if (raw == null || raw.isBlank()) {
      return CORE;
    }
    return switch (raw.trim().toUpperCase()) {
      case "CORE" -> CORE;
      case "EDGE" -> EDGE;
      case "BRANCH" -> BRANCH;
      case "MODULE" -> MODULE;
      default -> throw new LicenseTokenException("Jenis lisensi token tidak valid.");
    };
  }
}
