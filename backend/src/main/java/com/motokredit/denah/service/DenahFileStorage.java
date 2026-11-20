package com.motokredit.denah.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.config.FileStorageProperties;
import com.motokredit.debitur.service.FileStorageService;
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
public class DenahFileStorage {

  private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png");

  private final Path root;

  public DenahFileStorage(FileStorageProperties properties) {
    this.root = Paths.get(properties.getFileStoragePathDenah()).toAbsolutePath().normalize();
    try {
      Files.createDirectories(this.root);
    } catch (IOException e) {
      throw new IllegalStateException("Gagal membuat folder denah: " + this.root, e);
    }
  }

  public String storeMap(long titikId, byte[] png) {
    return write("maps/" + titikId + ".png", png);
  }

  public String storeTambahanFoto(long titikId, MultipartFile file) {
    if (file == null || file.isEmpty()) {
      return null;
    }
    if (file.getSize() > FileStorageService.LOKASI_MAX_BYTES) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Ukuran foto lokasi maksimal 250 KB.");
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
    try {
      return write(
          "tambahan/" + titikId + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + ext,
          file.getBytes());
    } catch (IOException e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyimpan foto lokasi.");
    }
  }

  public byte[] read(String relativePath) {
    Path file = resolve(relativePath);
    try {
      if (!Files.isRegularFile(file)) {
        throw new ApiException(HttpStatus.NOT_FOUND, "Berkas denah tidak ditemukan.");
      }
      return Files.readAllBytes(file);
    } catch (ApiException ex) {
      throw ex;
    } catch (IOException ex) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Berkas denah tidak ditemukan.");
    }
  }

  public void delete(String relativePath) {
    if (relativePath == null || relativePath.isBlank() || relativePath.contains("..")) {
      return;
    }
    try {
      Path file = root.resolve(relativePath).normalize();
      if (file.startsWith(root) && !Files.isDirectory(file)) {
        Files.deleteIfExists(file);
      }
    } catch (IOException ignored) {
      // Berkas yatim tidak menggagalkan clear map.
    }
  }

  private String write(String relative, byte[] bytes) {
    Path target = resolve(relative);
    try {
      Files.createDirectories(target.getParent());
      Files.write(target, bytes);
      return root.relativize(target).toString().replace('\\', '/');
    } catch (IOException e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyimpan berkas denah.");
    }
  }

  private Path resolve(String relativePath) {
    if (relativePath == null || relativePath.isBlank() || relativePath.contains("..")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Path berkas denah tidak valid.");
    }
    Path file = root.resolve(relativePath).normalize();
    if (!file.startsWith(root)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Path berkas denah tidak valid.");
    }
    return file;
  }

  private static String extensionOf(String name) {
    if (name == null || !name.contains(".")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nama file upload tidak valid.");
    }
    return name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
  }
}
