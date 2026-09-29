package com.motokredit.access.service;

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
public class UserAvatarStorageService {

  private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png");
  private static final long MAX_BYTES = 2L * 1024 * 1024;

  private final Path root;

  public UserAvatarStorageService(FileStorageProperties properties) {
    this.root = Paths.get(properties.getFileStoragePathAvatar()).toAbsolutePath().normalize();
    try {
      Files.createDirectories(this.root);
    } catch (IOException e) {
      throw new IllegalStateException("Gagal membuat folder upload avatar: " + this.root, e);
    }
  }

  public String storeAvatar(Long userId, MultipartFile file) {
    if (file == null || file.isEmpty()) {
      return null;
    }
    validateImage(file);
    String ext = extensionOf(file.getOriginalFilename());
    try {
      Path dir = root.resolve(String.valueOf(userId));
      Files.createDirectories(dir);
      deleteExistingAvatars(dir);
      String filename = "avatar_" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
      Path target = dir.resolve(filename);
      file.transferTo(target);
      return root.relativize(target).toString().replace('\\', '/');
    } catch (IOException e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menyimpan foto profil.");
    }
  }

  public Resource loadAvatar(String avatarPath) {
    if (avatarPath == null || avatarPath.isBlank()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Foto profil tidak ditemukan");
    }
    try {
      Path file = root.resolve(avatarPath).normalize();
      if (!file.startsWith(root) || !Files.exists(file)) {
        throw new ApiException(HttpStatus.NOT_FOUND, "Foto profil tidak ditemukan");
      }
      Resource resource = new UrlResource(file.toUri());
      if (!resource.exists() || !resource.isReadable()) {
        throw new ApiException(HttpStatus.NOT_FOUND, "Foto profil tidak ditemukan");
      }
      return resource;
    } catch (ApiException ex) {
      throw ex;
    } catch (Exception ex) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Foto profil tidak ditemukan");
    }
  }

  public void deleteAvatarFile(String avatarPath) {
    if (avatarPath == null || avatarPath.isBlank()) {
      return;
    }
    try {
      Path file = root.resolve(avatarPath).normalize();
      if (file.startsWith(root)) {
        Files.deleteIfExists(file);
      }
    } catch (IOException ignored) {
      // best effort
    }
  }

  private void deleteExistingAvatars(Path dir) throws IOException {
    if (!Files.isDirectory(dir)) {
      return;
    }
    try (var stream = Files.list(dir)) {
      stream.filter(Files::isRegularFile).forEach(path -> {
        try {
          Files.deleteIfExists(path);
        } catch (IOException ignored) {
          // best effort
        }
      });
    }
  }

  private void validateImage(MultipartFile file) {
    if (file.getSize() > MAX_BYTES) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Ukuran foto maksimal 2MB.");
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
