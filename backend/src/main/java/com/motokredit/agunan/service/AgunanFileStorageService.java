package com.motokredit.agunan.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.config.FileStorageProperties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AgunanFileStorageService {

  private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png");
  private static final long MAX_BYTES = 2L * 1024 * 1024;

  private final Path root;

  public AgunanFileStorageService(FileStorageProperties properties) {
    this.root = Paths.get(properties.getFileStoragePathAgunan()).toAbsolutePath().normalize();
    try {
      Files.createDirectories(this.root);
    } catch (IOException e) {
      throw new IllegalStateException("Gagal membuat folder upload agunan: " + this.root, e);
    }
  }

  public String storeFoto(Long agunanId, MultipartFile file) {
    if (file == null || file.isEmpty()) {
      return null;
    }
    validateImage(file);
    String ext = extensionOf(file.getOriginalFilename());
    Path dir = root.resolve(String.valueOf(agunanId));
    try {
      Files.createDirectories(dir);
      String filename = "foto_" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
      Path target = dir.resolve(filename);
      file.transferTo(target);
      return root.relativize(target).toString().replace('\\', '/');
    } catch (IOException e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyimpan foto agunan.");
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

  /** Tolak berkas tidak valid sebelum request pengkinian dibuat. */
  public void assertUploadableImage(MultipartFile file) {
    if (file == null || file.isEmpty()) {
      return;
    }
    validateImage(file);
  }

  /**
   * Simpan foto usulan di {@code pengkinian/{requestId}/}. Tidak menyentuh folder agunan live.
   */
  public String storePengkinianFoto(long requestId, String slot, MultipartFile file) {
    if (file == null || file.isEmpty()) {
      return null;
    }
    if (requestId <= 0) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Folder pengkinian belum siap.");
    }
    String safeSlot = requireStagingSlot(slot);
    validateImage(file);
    String ext = extensionOf(file.getOriginalFilename());
    Path dir = root.resolve("pengkinian").resolve(Long.toString(requestId));
    try {
      Files.createDirectories(dir);
      String filename = safeSlot + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
      Path target = dir.resolve(filename).normalize();
      if (!target.startsWith(root)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Path berkas pengkinian tidak valid.");
      }
      file.transferTo(target);
      return root.relativize(target).toString().replace('\\', '/');
    } catch (IOException e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyimpan foto pengkinian agunan.");
    }
  }

  /** Salin berkas staged ke folder agunan live. Berkas staged tidak dihapus di sini. */
  public String copyStagedToAgunanFoto(Long agunanId, String stagedRelativePath) {
    if (agunanId == null || agunanId <= 0) {
      throw new ApiException(HttpStatus.CONFLICT, "Agunan pengkinian tidak valid.");
    }
    Path source = resolveInsideRoot(stagedRelativePath);
    String relative = root.relativize(source).toString().replace('\\', '/');
    if (!relative.startsWith("pengkinian/")) {
      throw new ApiException(HttpStatus.CONFLICT, "Berkas foto pengkinian tidak valid.");
    }
    if (!Files.isRegularFile(source)) {
      throw new ApiException(HttpStatus.CONFLICT, "Berkas foto pengkinian tidak ditemukan.");
    }
    String ext = extensionOf(source.getFileName().toString());
    Path dir = root.resolve(String.valueOf(agunanId));
    try {
      Files.createDirectories(dir);
      String filename = "foto_" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
      Path target = dir.resolve(filename).normalize();
      if (!target.startsWith(root)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Path berkas tidak valid.");
      }
      Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
      return root.relativize(target).toString().replace('\\', '/');
    } catch (IOException e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyalin foto pengkinian agunan.");
    }
  }

  /** Hapus satu berkas staged. Path di luar folder pengkinian diabaikan. */
  public void deleteStagedFile(String relativePath) {
    if (relativePath == null || relativePath.isBlank() || relativePath.contains("..")) {
      return;
    }
    String norm = relativePath.replace('\\', '/');
    if (!norm.startsWith("pengkinian/")) {
      return;
    }
    try {
      Path file = root.resolve(norm).normalize();
      if (file.startsWith(root) && Files.isRegularFile(file)) {
        Files.deleteIfExists(file);
      }
    } catch (IOException ignored) {
      // Berkas yatim lebih aman daripada menggagalkan putusan.
    }
  }

  /** Hapus folder {@code pengkinian/{requestId}} saja. Tidak menyentuh folder agunan live. */
  public void deletePengkinianDirectory(long requestId) {
    if (requestId <= 0) {
      return;
    }
    Path dir = root.resolve("pengkinian").resolve(Long.toString(requestId)).normalize();
    if (!dir.startsWith(root) || !Files.exists(dir)) {
      return;
    }
    try (var stream = Files.walk(dir)) {
      stream.sorted(Comparator.reverseOrder()).forEach(this::deleteQuietPath);
    } catch (IOException ignored) {
      // Berkas yatim lebih aman daripada menggagalkan putusan.
    }
  }

  /** Salin berkas eksternal (mis. foto Persediaan) ke folder agunan live. */
  public String copyFromExternalFile(Long agunanId, Path source, String originalFilename) {
    if (agunanId == null || agunanId <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Agunan tidak valid untuk salin foto.");
    }
    if (source == null || !Files.isRegularFile(source)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Berkas sumber foto tidak valid.");
    }
    String ext = extensionOf(originalFilename != null ? originalFilename : source.getFileName().toString());
    Path dir = root.resolve(String.valueOf(agunanId));
    try {
      Files.createDirectories(dir);
      String filename = "foto_" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
      Path target = dir.resolve(filename).normalize();
      if (!target.startsWith(root)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Path berkas tidak valid.");
      }
      Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
      return root.relativize(target).toString().replace('\\', '/');
    } catch (IOException e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyalin foto ke Agunan.");
    }
  }

  public void deleteFotoFile(String relativePath) {
    if (relativePath == null || relativePath.isBlank() || relativePath.contains("..")) {
      return;
    }
    String norm = relativePath.replace('\\', '/');
    if (norm.startsWith("pengkinian/") || norm.contains("/pengkinian/")) {
      return;
    }
    try {
      Path file = root.resolve(norm).normalize();
      if (file.startsWith(root) && Files.isRegularFile(file)) {
        Files.deleteIfExists(file);
      }
    } catch (IOException ignored) {
      // best-effort
    }
  }

  private Path resolveInsideRoot(String relativePath) {
    if (relativePath == null || relativePath.isBlank() || relativePath.contains("..")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Path berkas tidak valid.");
    }
    Path file = root.resolve(relativePath).normalize();
    if (!file.startsWith(root)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Path berkas tidak valid.");
    }
    return file;
  }

  private void deleteQuietPath(Path path) {
    try {
      Files.deleteIfExists(path);
    } catch (IOException ignored) {
      // Berkas yatim lebih aman daripada menggagalkan putusan.
    }
  }

  private static String requireStagingSlot(String slot) {
    String key = slot == null ? "" : slot.trim().toLowerCase(Locale.ROOT);
    if (!key.matches("[a-z0-9]{1,32}")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Slot foto pengkinian tidak valid.");
    }
    return key;
  }

  private void validateImage(MultipartFile file) {
    if (file.getSize() > MAX_BYTES) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Ukuran file maksimal 2MB.");
    }
    String contentType = file.getContentType();
    if (contentType == null
        || !(contentType.equalsIgnoreCase("image/jpeg")
            || contentType.equalsIgnoreCase("image/png")
            || contentType.equalsIgnoreCase("image/jpg"))) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Format foto harus JPG atau PNG.");
    }
    String ext = extensionOf(file.getOriginalFilename());
    if (!ALLOWED_EXT.contains(ext)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Ekstensi foto harus .jpg / .jpeg / .png.");
    }
  }

  private static String extensionOf(String name) {
    if (name == null || !name.contains(".")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nama file upload tidak valid.");
    }
    return name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
  }
}
