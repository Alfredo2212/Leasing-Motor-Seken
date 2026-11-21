package com.xentrix.hq.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HqZipSupportTest {

  @Test
  void zipIncludesManifestAndSkipsEnv(@TempDir Path dir) throws Exception {
    Files.writeString(dir.resolve("manifest.json"), "{\"to\":\"1.0.5\"}");
    Path payload = dir.resolve("payload");
    Files.createDirectories(payload);
    Files.writeString(payload.resolve("hello.txt"), "ok");
    Files.writeString(dir.resolve(".env"), "SECRET=1");

    byte[] zip = HqZipSupport.zipDirectory(dir);
    boolean sawManifest = false;
    boolean sawEnv = false;
    boolean sawHello = false;
    try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zip))) {
      ZipEntry entry;
      while ((entry = zis.getNextEntry()) != null) {
        if (entry.getName().equals("manifest.json")) {
          sawManifest = true;
        }
        if (entry.getName().endsWith(".env")) {
          sawEnv = true;
        }
        if (entry.getName().equals("payload/hello.txt")) {
          sawHello = true;
          assertTrue(new String(zis.readAllBytes(), StandardCharsets.UTF_8).contains("ok"));
        }
      }
    }
    assertTrue(sawManifest);
    assertTrue(sawHello);
    assertFalse(sawEnv);
  }
}
