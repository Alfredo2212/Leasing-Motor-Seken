package com.xentrix.hq.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class HqZipSupport {

  private HqZipSupport() {}

  static byte[] zipDirectory(Path root) {
    ByteArrayOutputStream bos = new ByteArrayOutputStream();
    try (ZipOutputStream zos = new ZipOutputStream(bos)) {
      Files.walkFileTree(
          root,
          new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
              String name = root.relativize(file).toString().replace('\\', '/');
              if (name.endsWith(".DS_Store") || name.contains("__MACOSX")) {
                return FileVisitResult.CONTINUE;
              }
              // Staging = Delta: jangan sertakan .env / installers.
              // Full HQ memakai arsip zip siap-pakai (termasuk installers), bukan folder ini.
              if (name.equals(".env")
                  || name.endsWith("/.env")
                  || name.startsWith("payload/.env")
                  || name.contains("/installers/")) {
                return FileVisitResult.CONTINUE;
              }
              zos.putNextEntry(new ZipEntry(name));
              try (InputStream in = Files.newInputStream(file)) {
                in.transferTo(zos);
              }
              zos.closeEntry();
              return FileVisitResult.CONTINUE;
            }
          });
    } catch (IOException ex) {
      throw new ResponseStatusException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Gagal membuat zip dari arsip staging.");
    }
    return bos.toByteArray();
  }

  static byte[] readFile(Path file) {
    try {
      return Files.readAllBytes(file);
    } catch (IOException ex) {
      throw new ResponseStatusException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Gagal membaca arsip zip.");
    }
  }

  static void copy(byte[] data, OutputStream out) throws IOException {
    out.write(data);
  }
}
