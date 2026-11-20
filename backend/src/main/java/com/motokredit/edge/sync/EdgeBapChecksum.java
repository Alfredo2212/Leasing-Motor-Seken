package com.motokredit.edge.sync;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

public final class EdgeBapChecksum {

  private EdgeBapChecksum() {}

  public static String sha256(byte[] data) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256").digest(data);
      return HexFormat.of().formatHex(digest).toLowerCase(Locale.ROOT);
    } catch (NoSuchAlgorithmException ex) {
      throw new IllegalStateException("SHA-256 tidak tersedia.", ex);
    }
  }

  public static void assertMatch(String expectedSha, long expectedSize, byte[] data) {
    if (data == null || data.length != expectedSize) {
      throw new IllegalStateException("Ukuran foto BAP tidak cocok.");
    }
    String actual = sha256(data);
    if (expectedSha == null || !actual.equalsIgnoreCase(expectedSha.trim())) {
      throw new IllegalStateException("Checksum foto BAP tidak cocok.");
    }
  }
}
