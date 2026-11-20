package com.motokredit.pembukuan.persediaan.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.config.FileStorageProperties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PersediaanFileStorageService {

  private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png");
  private static final long MAX_BYTES = 2L * 1024 * 1024;

  private final Path root;

  public PersediaanFileStorageService(FileStorageProperties properties) {
    this.root =
        Paths.get(properties.getFileStoragePathPersediaan()).toAbsolutePath().normalize();
    try {
      Files.createDirectories(this.root);
    } catch (IOException e) {
      throw new IllegalStateException("Gagal membuat folder upload persediaan: " + this.root, e);
    }
  }

  public String storeFoto(Long persediaanId, MultipartFile file) {
    if (file == null || file.isEmpty()) {
      return null;
    }
    validateImage(file);
    String ext = extensionOf(file.getOriginalFilename());
    Path dir = root.resolve(String.valueOf(persediaanId));
    try {
      Files.createDirectories(dir);
      String filename = "foto_" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
      Path target = dir.resolve(filename);
      file.transferTo(target);
      return root.relativize(target).toString().replace('\\', '/');
    } catch (IOException e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyimpan foto Persediaan.");
    }
  }

  public org.springframework.core.io.Resource loadFoto(String relativePath) {
    if (relativePath == null || relativePath.isBlank()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Foto tidak ditemukan.");
    }
    try {
      Path file = root.resolve(relativePath).normalize();
      if (!file.startsWith(root) || !Files.exists(file) || !Files.isRegularFile(file)) {
        throw new ApiException(HttpStatus.NOT_FOUND, "Foto tidak ditemukan.");
      }
      org.springframework.core.io.Resource resource =
          new org.springframework.core.io.UrlResource(file.toUri());
      if (!resource.exists() || !resource.isReadable()) {
        throw new ApiException(HttpStatus.NOT_FOUND, "Foto tidak ditemukan.");
      }
      return resource;
    } catch (ApiException e) {
      throw e;
    } catch (Exception e) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Foto tidak ditemukan.");
    }
  }

  public void assertUploadableImage(MultipartFile file) {
    if (file == null || file.isEmpty()) {
      return;
    }
    validateImage(file);
  }

  /** Absolute path di dalam root storage (untuk copy ke Agunan saat convert). */
  public Path resolveExistingFile(String relativePath) {
    if (relativePath == null || relativePath.isBlank() || relativePath.contains("..")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Path foto Persediaan tidak valid.");
    }
    Path file = root.resolve(relativePath).normalize();
    if (!file.startsWith(root) || !Files.isRegularFile(file)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Foto Persediaan tidak ditemukan.");
    }
    return file;
  }

  public void deleteFotoFile(String relativePath) {
    if (relativePath == null || relativePath.isBlank() || relativePath.contains("..")) {
      return;
    }
    try {
      Path file = root.resolve(relativePath).normalize();
      if (file.startsWith(root) && Files.isRegularFile(file)) {
        Files.deleteIfExists(file);
      }
    } catch (IOException ignored) {
      // Berkas yatim lebih aman daripada menggagalkan putusan.
    }
  }

  private void validateImage(MultipartFile file) {
    if (file.getSize() > MAX_BYTES) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Ukuran foto maksimal 2 MB.");
    }
    String ext = extensionOf(file.getOriginalFilename());
    if (!ALLOWED_EXT.contains(ext)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Format foto harus JPG atau PNG.");
    }
  }

  private static String extensionOf(String filename) {
    if (filename == null || !filename.contains(".")) {
      return "";
    }
    return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
  }
}
