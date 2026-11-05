package com.motokredit.license;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Kode permintaan lisensi untuk PC ini.
 *
 * <p>Rahasia mesin dibaca dari {@code MOTOKREDIT_MACHINE_ID}. Bila variabel itu kosong, berkas
 * {@code data/license-machine-id} dipakai atau dibuat sekali dengan nilai acak yang tetap. Kontainer
 * tidak membaca {@code /etc/machine-id}.
 *
 * <p>Kode kanonik adalah 25 simbol dari 125 bit pertama SHA-256 atas byte UTF-8 rahasia yang sudah
 * di-trim. Bit diambil dari yang paling signifikan. Tiap 5 bit adalah indeks alfabet
 * {@code ABCDEFGHJKLMNPQRSTUVWXYZ23456789}. Bentuk tampilan menyisipkan tanda minus setiap 5 simbol.
 */
@Component
public final class LicenseRequestCode {

  static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  static final String MACHINE_ID_ENV = "MOTOKREDIT_MACHINE_ID";
  static final Path FALLBACK_FILE = Path.of("data", "license-machine-id");
  private static final int CANONICAL_LENGTH = 25;
  private static final int BITS_PER_SYMBOL = 5;

  static {
    if (ALPHABET.length() != 32) {
      throw new IllegalStateException("Alfabet kode permintaan lisensi harus 32 simbol.");
    }
  }

  private final String canonical;
  private final String display;

  /** Rahasia dari lingkungan proses, atau berkas lokal bila lingkungan kosong. */
  @Autowired
  public LicenseRequestCode() {
    this(resolveSecret(System.getenv(MACHINE_ID_ENV), FALLBACK_FILE));
  }

  /** Tes dan pemanggil yang sudah memegang rahasia mesin. */
  public LicenseRequestCode(String machineSecret) {
    this.canonical = encode(machineSecret);
    this.display = group(this.canonical);
  }

  public String canonical() {
    return canonical;
  }

  public String display() {
    return display;
  }

  /** True when {@code value} is the 25-character canonical code, with no dashes. */
  public static boolean isCanonical(String value) {
    if (value == null || value.length() != CANONICAL_LENGTH) {
      return false;
    }
    for (int i = 0; i < CANONICAL_LENGTH; i++) {
      if (ALPHABET.indexOf(value.charAt(i)) < 0) {
        return false;
      }
    }
    return true;
  }

  /**
   * Rahasia yang sudah di-trim. Nilai lingkungan yang berisi teks menang atas berkas. Nilai kosong
   * membuat berkas bila belum ada, lalu memakai isinya pada pemanggilan berikutnya.
   */
  static String resolveSecret(String environmentValue, Path fallbackFile) {
    String fromEnvironment = environmentValue == null ? "" : environmentValue.trim();
    if (!fromEnvironment.isEmpty()) {
      return fromEnvironment;
    }
    return readOrCreate(fallbackFile);
  }

  private static synchronized String readOrCreate(Path file) {
    try {
      if (Files.isRegularFile(file)) {
        String existing = Files.readString(file, StandardCharsets.UTF_8).trim();
        if (!existing.isEmpty()) {
          return existing;
        }
      }
      Path parent = file.getParent();
      if (parent != null) {
        Files.createDirectories(parent);
      }
      String created = UUID.randomUUID().toString();
      Files.writeString(
          file,
          created + "\n",
          StandardCharsets.UTF_8,
          StandardOpenOption.CREATE,
          StandardOpenOption.TRUNCATE_EXISTING,
          StandardOpenOption.WRITE);
      return Files.readString(file, StandardCharsets.UTF_8).trim();
    } catch (IOException ex) {
      throw new IllegalStateException("Berkas identitas mesin lisensi tidak dapat disiapkan.", ex);
    }
  }

  private static String encode(String machineSecret) {
    String secret = machineSecret == null ? "" : machineSecret.trim();
    byte[] digest = sha256(secret.getBytes(StandardCharsets.UTF_8));
    StringBuilder canonical = new StringBuilder(CANONICAL_LENGTH);
    for (int symbol = 0; symbol < CANONICAL_LENGTH; symbol++) {
      canonical.append(ALPHABET.charAt(readBits(digest, symbol * BITS_PER_SYMBOL)));
    }
    return canonical.toString();
  }

  private static int readBits(byte[] digest, int bitOffset) {
    int value = 0;
    for (int bit = 0; bit < BITS_PER_SYMBOL; bit++) {
      int position = bitOffset + bit;
      int unsigned = digest[position >>> 3] & 0xFF;
      value = (value << 1) | ((unsigned >>> (7 - (position & 7))) & 1);
    }
    return value;
  }

  private static String group(String canonical) {
    StringBuilder display = new StringBuilder(CANONICAL_LENGTH + 4);
    for (int start = 0; start < CANONICAL_LENGTH; start += BITS_PER_SYMBOL) {
      if (start > 0) {
        display.append('-');
      }
      display.append(canonical, start, start + BITS_PER_SYMBOL);
    }
    return display.toString();
  }

  private static byte[] sha256(byte[] input) {
    try {
      return MessageDigest.getInstance("SHA-256").digest(input);
    } catch (NoSuchAlgorithmException ex) {
      throw new IllegalStateException("SHA-256 tidak tersedia.", ex);
    }
  }
}
