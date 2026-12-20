package com.xentrix.hq.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.xentrix.hq.config.HqProperties;
import com.xentrix.hq.web.dto.HqPackageRequestDto;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.server.ResponseStatusException;

class HqPackageResolveTest {

  @TempDir Path root;
  HqPackageService service;

  @BeforeEach
  void setUp() throws Exception {
    Path archive = root.resolve("archive");
    Files.createDirectories(archive);

    Path staging = root.resolve("staging/1.0.9");
    Files.createDirectories(staging);
    Files.writeString(
        staging.resolve("manifest.json"),
        """
        {"from":["1.0.8"],"to":"1.0.9","notes":"delta staging"}
        """);

    writeDeltaZip(archive.resolve("Xentrix-update-1.0.10.zip"), "1.0.9", "1.0.10");
    writeFullZip(archive.resolve("Xentrix-full-1.0.12.zip"), "1.0.12");

    HqProperties props = new HqProperties();
    props.setPackageArchiveDir(root.toString());
    HqPackageArchiveCatalog catalog = new HqPackageArchiveCatalog(props);
    service = new HqPackageService(catalog, null, null, null);
  }

  @Test
  void updateSequentialUsesDelta() {
    var resolved =
        service.resolveRequest(new HqPackageRequestDto(1L, "UPDATE", "1.0.9", "1.0.8", null));
    assertEquals("DELTA", resolved.kind());
    assertEquals("Xentrix-update-1.0.9.zip", resolved.filename());
    assertEquals("1.0.8 → 1.0.9", resolved.rangeLabel());
  }

  @Test
  void updateLoncatUsesFull() {
    var resolved =
        service.resolveRequest(new HqPackageRequestDto(1L, "UPDATE", "1.0.12", "1.0.8", null));
    assertEquals("FULL", resolved.kind());
    assertEquals("Xentrix.zip", resolved.filename());
    assertEquals("1.0.8 → 1.0.12", resolved.rangeLabel());
    assertTrue(resolved.instruction().contains("1.0.8 → 1.0.12"));
  }

  @Test
  void updateWrongFromWithoutFullFails() {
    ResponseStatusException ex =
        assertThrows(
            ResponseStatusException.class,
            () ->
                service.resolveRequest(
                    new HqPackageRequestDto(1L, "UPDATE", "1.0.10", "1.0.8", null)));
    assertTrue(ex.getReason().contains("Loncat butuh arsip Full"));
  }

  @Test
  void fromHintAllowsParsesList() {
    assertTrue(HqPackageArchiveCatalog.fromHintAllows("1.0.8, 1.0.7", "1.0.8"));
    assertTrue(HqPackageArchiveCatalog.fromHintAllows("1.0.9", "1.0.9"));
  }

  private static void writeDeltaZip(Path zip, String from, String to) throws Exception {
    try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zip))) {
      zos.putNextEntry(new ZipEntry("manifest.json"));
      String json =
          "{\"from\":[\"" + from + "\"],\"to\":\"" + to + "\",\"notes\":\"t\"}";
      zos.write(json.getBytes(StandardCharsets.UTF_8));
      zos.closeEntry();
    }
  }

  private static void writeFullZip(Path zip, String ver) throws Exception {
    try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zip))) {
      zos.putNextEntry(new ZipEntry("Xentrix/VERSION"));
      zos.write(ver.getBytes(StandardCharsets.UTF_8));
      zos.closeEntry();
    }
  }
}
