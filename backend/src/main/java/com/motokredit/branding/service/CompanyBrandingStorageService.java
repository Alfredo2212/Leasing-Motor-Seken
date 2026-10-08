package com.motokredit.branding.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.config.FileStorageProperties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CompanyBrandingStorageService {

  private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp");
  private static final long LOGO_MAX_BYTES = 2L * 1024 * 1024;
  private static final long LOGIN_BG_MAX_BYTES = 5L * 1024 * 1024;

  private final Path root;

  public CompanyBrandingStorageService(FileStorageProperties properties) {
    this.root = Paths.get(properties.getFileStoragePathCompany()).toAbsolutePath().normalize();
    try {
      Files.createDirectories(this.root);
    } catch (IOException e) {
      throw new IllegalStateException("Gagal membuat folder upload branding: " + this.root, e);
    }
  }

  public String storeLogo(MultipartFile file) {
    return store(file, "logo", LOGO_MAX_BYTES, "Ukuran logo maksimal 2MB.");
  }

  public String storeLoginBackground(MultipartFile file) {
    return store(file, "login-bg", LOGIN_BG_MAX_BYTES, "Ukuran gambar latar login maksimal 5MB.");
  }

  public Resource load(String relativePath) {
    if (relativePath == null || relativePath.isBlank()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "File branding tidak ditemukan");
    }
    try {
      Path file = root.resolve(relativePath).normalize();
      if (!file.startsWith(root) || !Files.exists(file)) {
        throw new ApiException(HttpStatus.NOT_FOUND, "File branding tidak ditemukan");
      }
      Resource resource = new UrlResource(file.toUri());
      if (!resource.exists() || !resource.isReadable()) {
        throw new ApiException(HttpStatus.NOT_FOUND, "File branding tidak ditemukan");
      }
      return resource;
    } catch (ApiException ex) {
      throw ex;
    } catch (Exception ex) {
      throw new ApiException(HttpStatus.NOT_FOUND, "File branding tidak ditemukan");
    }
  }

  public void deleteFile(String relativePath) {
    if (relativePath == null || relativePath.isBlank()) {
      return;
    }
    try {
      Path file = root.resolve(relativePath).normalize();
      if (file.startsWith(root)) {
        Files.deleteIfExists(file);
      }
    } catch (IOException ignored) {
      // best effort
    }
  }

  private String store(MultipartFile file, String prefix, long maxBytes, String sizeMessage) {
    if (file == null || file.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "File upload wajib diisi.");
    }
    validateImage(file, maxBytes, sizeMessage);
    String ext = extensionOf(file.getOriginalFilename());
    try {
      deleteMatchingPrefix(prefix);
      String filename = prefix + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
      Path target = root.resolve(filename);
      file.transferTo(target);
      return root.relativize(target).toString().replace('\\', '/');
    } catch (IOException e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyimpan file branding.");
    }
  }

  private void deleteMatchingPrefix(String prefix) throws IOException {
    if (!Files.isDirectory(root)) {
      return;
    }
    try (var stream = Files.list(root)) {
      stream
          .filter(Files::isRegularFile)
          .filter(path -> path.getFileName().toString().startsWith(prefix + "_"))
          .forEach(path -> {
            try {
              Files.deleteIfExists(path);
            } catch (IOException ignored) {
              // best effort
            }
          });
    }
  }

  private void validateImage(MultipartFile file, long maxBytes, String sizeMessage) {
    if (file.getSize() > maxBytes) {
      throw new ApiException(HttpStatus.BAD_REQUEST, sizeMessage);
    }
    String contentType = file.getContentType();
    if (contentType == null
        || !(contentType.equalsIgnoreCase("image/jpeg")
            || contentType.equalsIgnoreCase("image/jpg")
            || contentType.equalsIgnoreCase("image/png")
            || contentType.equalsIgnoreCase("image/webp"))) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Format gambar harus JPG, PNG, atau WebP.");
    }
    String ext = extensionOf(file.getOriginalFilename());
    if (!ALLOWED_EXT.contains(ext)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Ekstensi gambar harus .jpg / .jpeg / .png / .webp.");
    }
  }

  private static String extensionOf(String name) {
    if (name == null || !name.contains(".")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nama file upload tidak valid.");
    }
    return name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
  }
}
