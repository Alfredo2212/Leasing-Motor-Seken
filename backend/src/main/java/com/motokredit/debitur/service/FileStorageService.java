package com.motokredit.debitur.service;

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
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {

  private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png");
  private static final long MAX_BYTES = 2L * 1024 * 1024;
  public static final long LOKASI_MAX_BYTES = 250L * 1024;

  private final Path root;

  public FileStorageService(FileStorageProperties properties) {
    this.root = Paths.get(properties.getFileStoragePathNasabah()).toAbsolutePath().normalize();
    try {
      Files.createDirectories(this.root);
    } catch (IOException e) {
      throw new IllegalStateException("Gagal membuat folder upload nasabah: " + this.root, e);
    }
  }

  public String storeDebiturFoto(String cif, String jenis, MultipartFile file) {
    if (file == null || file.isEmpty()) {
      return null;
    }
    validateImage(file, MAX_BYTES, "Ukuran file maksimal 2MB.");
    String ext = extensionOf(file.getOriginalFilename());
    Path dir = root.resolve(cif);
    try {
      Files.createDirectories(dir);
      String filename = jenis + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
      Path target = dir.resolve(filename);
      file.transferTo(target);
      return root.relativize(target).toString().replace('\\', '/');
    } catch (IOException e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyimpan file upload.");
    }
  }

  /** Tolak file tidak valid sebelum request pengkinian dibuat. */
  public void assertUploadableImage(MultipartFile file) {
    if (file == null || file.isEmpty()) {
      return;
    }
    validateImage(file, MAX_BYTES, "Ukuran file maksimal 2MB.");
  }

  public void assertLokasiImage(MultipartFile file) {
    if (file == null || file.isEmpty()) {
      return;
    }
    validateImage(file, LOKASI_MAX_BYTES, "Ukuran foto lokasi maksimal 250 KB.");
  }

  /** Foto lokasi KTP / domisili / kantor. Hard max 250 KB. */
  public String storeLokasiFoto(String cif, String jenis, MultipartFile file) {
    if (file == null || file.isEmpty()) {
      return null;
    }
    String safe = requireLokasiSlot(jenis);
    validateImage(file, LOKASI_MAX_BYTES, "Ukuran foto lokasi maksimal 250 KB.");
    String ext = extensionOf(file.getOriginalFilename());
    Path dir = root.resolve(cif);
    try {
      Files.createDirectories(dir);
      String filename = safe + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
      Path target = dir.resolve(filename);
      file.transferTo(target);
      return root.relativize(target).toString().replace('\\', '/');
    } catch (IOException e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyimpan foto lokasi.");
    }
  }

  /**
   * Simpan foto usulan di {@code pengkinian/{requestId}/}. Tidak menyentuh folder CIF live.
   */
  public String storePengkinianFoto(long requestId, String slot, MultipartFile file) {
    if (file == null || file.isEmpty()) {
      return null;
    }
    if (requestId <= 0) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Folder pengkinian belum siap.");
    }
    String safeSlot = requireFotoSlot(slot);
    if (safeSlot.startsWith("lokasi-")) {
      validateImage(file, LOKASI_MAX_BYTES, "Ukuran foto lokasi maksimal 250 KB.");
    } else {
      validateImage(file, MAX_BYTES, "Ukuran file maksimal 2MB.");
    }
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
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyimpan file pengkinian.");
    }
  }

  /** Salin berkas staged ke folder CIF. Berkas staged tidak dihapus di sini. */
  public String copyStagedToDebiturFoto(String cif, String slot, String stagedRelativePath) {
    String safeSlot = requireFotoSlot(slot);
    Path source = resolveInsideRoot(stagedRelativePath);
    if (!Files.isRegularFile(source)) {
      throw new ApiException(HttpStatus.CONFLICT, "Berkas foto pengkinian tidak ditemukan.");
    }
    String ext = extensionOf(source.getFileName().toString());
    Path dir = root.resolve(cif);
    try {
      Files.createDirectories(dir);
      String filename = safeSlot + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
      Path target = dir.resolve(filename).normalize();
      if (!target.startsWith(root)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Path berkas tidak valid.");
      }
      Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
      return root.relativize(target).toString().replace('\\', '/');
    } catch (IOException e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyalin foto pengkinian.");
    }
  }

  /** Hapus satu berkas di bawah root. Gagal hapus tidak menggagalkan transaksi. */
  public void deleteStoredFile(String relativePath) {
    if (relativePath == null || relativePath.isBlank() || relativePath.contains("..")) {
      return;
    }
    try {
      Path file = root.resolve(relativePath).normalize();
      if (!file.startsWith(root) || Files.isDirectory(file)) {
        return;
      }
      Files.deleteIfExists(file);
    } catch (IOException ignored) {
      // Berkas yatim lebih aman daripada menggagalkan putusan.
    }
  }

  /** Hapus folder {@code pengkinian/{requestId}} saja. Tidak menyentuh folder CIF. */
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

  public Resource loadFoto(String relativePath) {
    if (relativePath == null || relativePath.isBlank()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Foto tidak ditemukan.");
    }
    try {
      Path file = root.resolve(relativePath).normalize();
      if (!file.startsWith(root) || !Files.exists(file) || !Files.isRegularFile(file)) {
        throw new ApiException(HttpStatus.NOT_FOUND, "Foto tidak ditemukan.");
      }
      Resource resource = new UrlResource(file.toUri());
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

  private void validateImage(MultipartFile file, long maxBytes, String sizeMessage) {
    if (file.getSize() > maxBytes) {
      throw new ApiException(HttpStatus.BAD_REQUEST, sizeMessage);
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

  private static String requireFotoSlot(String slot) {
    String key = slot == null ? "" : slot.trim().toLowerCase(Locale.ROOT);
    if (!key.equals("nasabah")
        && !key.equals("ktp")
        && !key.equals("npwp")
        && !key.equals("lokasi-ktp")
        && !key.equals("lokasi-dom")
        && !key.equals("lokasi-kantor")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Slot foto pengkinian tidak valid.");
    }
    return key;
  }

  private static String requireLokasiSlot(String slot) {
    String key = slot == null ? "" : slot.trim().toLowerCase(Locale.ROOT);
    if (!key.equals("lokasi-ktp") && !key.equals("lokasi-dom") && !key.equals("lokasi-kantor")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Slot foto lokasi tidak valid.");
    }
    return key;
  }

  private static String extensionOf(String name) {
    if (name == null || !name.contains(".")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nama file upload tidak valid.");
    }
    return name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
  }
}
