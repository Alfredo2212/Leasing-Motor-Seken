package com.motokredit.license;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LicenseRequestCodeTest {

  private static final String SECRET = "motokredit-test-secret";
  private static final String CANONICAL = "DQRESNUZQUFQDQ8PTVJBHAHLL";
  private static final String DISPLAY = "DQRES-NUZQU-FQDQ8-PTVJB-HAHLL";
  private static final Pattern DISPLAY_PATTERN =
      Pattern.compile(
          "^[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]{5}(?:-[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]{5}){4}$");

  @Test
  void sameSecretAlwaysGivesTheSameCode() {
    LicenseRequestCode first = new LicenseRequestCode(SECRET);
    LicenseRequestCode second = new LicenseRequestCode(SECRET);
    LicenseRequestCode padded = new LicenseRequestCode("  " + SECRET + "\n");

    assertEquals(CANONICAL, first.canonical());
    assertEquals(DISPLAY, first.display());
    assertEquals(first.canonical(), second.canonical());
    assertEquals(first.display(), second.display());
    assertEquals(first.canonical(), padded.canonical());
    assertEquals(first.display(), padded.display());
  }

  @Test
  void differentSecretGivesADifferentCode() {
    LicenseRequestCode other = new LicenseRequestCode("other-machine-secret");

    assertEquals("79YEF9CU52CU98YQMEH3NQLGM", other.canonical());
    assertEquals("79YEF-9CU52-CU98Y-QMEH3-NQLGM", other.display());
    assertNotEquals(CANONICAL, other.canonical());
    assertNotEquals(DISPLAY, other.display());
  }

  @Test
  void displayCodeMatchesGroupedPattern() {
    String display = new LicenseRequestCode(SECRET).display();

    assertTrue(DISPLAY_PATTERN.matcher(display).matches());
    assertEquals(DISPLAY, display);
  }

  @Test
  void canonicalCodeIsTwentyFiveCharactersWithoutDashes() {
    LicenseRequestCode code = new LicenseRequestCode(SECRET);

    assertEquals(25, code.canonical().length());
    assertFalse(code.canonical().contains("-"));
    assertEquals(code.canonical(), code.display().replace("-", ""));
    assertEquals(CANONICAL, code.display().replace("-", ""));
  }

  @Test
  void fallbackFileIsTheStableDeveloperSecret(@TempDir Path dir) throws Exception {
    assertEquals(Path.of("data", "license-machine-id"), LicenseRequestCode.FALLBACK_FILE);

    Path file = dir.resolve("data/license-machine-id");
    String created = LicenseRequestCode.resolveSecret(null, file);
    String stored = Files.readString(file, StandardCharsets.UTF_8);
    assertEquals(created, stored.trim());
    assertFalse(created.isBlank());

    String again = LicenseRequestCode.resolveSecret(" \n", file);
    assertEquals(created, again);
    assertEquals(stored, Files.readString(file, StandardCharsets.UTF_8));
    assertEquals(
        new LicenseRequestCode(created).canonical(), new LicenseRequestCode(stored).canonical());
  }

  @Test
  void environmentSecretOverridesTheFile(@TempDir Path dir) throws Exception {
    Path file = dir.resolve("license-machine-id");
    Files.writeString(file, "kept-on-disk\n", StandardCharsets.UTF_8);

    assertEquals("from-env", LicenseRequestCode.resolveSecret(" from-env\n", file));
    assertEquals("kept-on-disk", Files.readString(file, StandardCharsets.UTF_8).trim());
  }
}
