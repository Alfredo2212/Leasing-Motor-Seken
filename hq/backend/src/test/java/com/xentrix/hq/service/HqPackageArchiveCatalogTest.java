package com.xentrix.hq.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HqPackageArchiveCatalogTest {

  @Test
  void deltaZipPattern() {
    Matcher m = HqPackageArchiveCatalog.DELTA_ZIP.matcher("Xentrix-update-1.0.5.zip");
    assertTrue(m.matches());
    assertEquals("1.0.5", m.group(1));
  }

  @Test
  void fullZipPattern() {
    Matcher m = HqPackageArchiveCatalog.FULL_ZIP.matcher("Xentrix-full-1.0.5.zip");
    assertTrue(m.matches());
    assertEquals("1.0.5", m.group(1));
  }

  @Test
  void readFromHint(@TempDir Path dir) throws Exception {
    Path manifest = dir.resolve("manifest.json");
    Files.writeString(
        manifest,
        """
        {
          "from": ["1.0.4"],
          "to": "1.0.5",
          "notes": "test"
        }
        """);
    assertEquals("1.0.4", HqPackageArchiveCatalog.readFromHint(manifest));
  }

  @Test
  void readFromHintMissing() {
    assertNull(HqPackageArchiveCatalog.readFromHint(Path.of("no-such-file.json")));
  }
}
