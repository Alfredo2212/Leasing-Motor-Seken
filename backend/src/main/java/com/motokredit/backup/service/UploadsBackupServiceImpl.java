package com.motokredit.backup.service;

import com.motokredit.backup.BackupConstants;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.config.FileStorageProperties;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Backup / restore file unggahan (nasabah, agunan, avatar, company). Folder audit dan database
 * tidak ikut.
 */
@Service
public class UploadsBackupServiceImpl implements UploadsBackupService {

  private static final Set<String> KNOWN_ZIP_ROOTS =
      Set.of(
          BackupConstants.UPLOAD_ZIP_ROOT_NASABAH,
          BackupConstants.UPLOAD_ZIP_ROOT_AGUNAN,
          BackupConstants.UPLOAD_ZIP_ROOT_AVATAR,
          BackupConstants.UPLOAD_ZIP_ROOT_COMPANY);

  private final FileStorageProperties fileStorageProperties;

  public UploadsBackupServiceImpl(FileStorageProperties fileStorageProperties) {
    this.fileStorageProperties = fileStorageProperties;
  }

  @Override
  public void zipTo(OutputStream out) {
    if (out == null) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Stream unduhan backup uploads tidak valid.");
    }

    List<UploadRoot> roots = assembleUploadRoots(fileStorageProperties);
    try {
      writeZip(out, roots);
    } catch (ApiException ex) {
      throw ex;
    } catch (IOException ex) {
      throw mapZipFailure(ex);
    }
  }

  @Override
  public void restoreFromZip(InputStream zip, String originalFilename, String confirmToken) {
    requireRestoreConfirmToken(confirmToken);
    requireZipFilename(originalFilename);
    if (zip == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "File zip uploads wajib diunggah untuk restore.");
    }

    List<UploadRoot> roots = assembleUploadRoots(fileStorageProperties);
    Path workDir = null;
    try {
      workDir = Files.createTempDirectory("motokredit-uploads-restore-");
      Path staging = workDir.resolve("staging");
      Files.createDirectories(staging);

      unpackZipToStaging(zip, staging);
      validateStagingStructure(staging);

      for (UploadRoot root : roots) {
        ensureLiveRootIsDirectoryOrAbsent(root);
        Path stagedRoot = staging.resolve(root.entryName());
        replaceRootAtomically(root.path(), stagedRoot);
      }
    } catch (ApiException ex) {
      throw ex;
    } catch (IOException ex) {
      throw mapRestoreFailure(ex);
    } finally {
      if (workDir != null) {
        deleteRecursivelyQuietly(workDir);
      }
    }
  }

  /**
   * Susun empat root upload dari {@code FILE_STORAGE_PATH_*} / {@link FileStorageProperties}. Nama
   * entri zip memakai label produk tetap (bukan path absolut di disk). Audit tidak pernah disertakan.
   */
  static List<UploadRoot> assembleUploadRoots(FileStorageProperties properties) {
    if (properties == null) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Konfigurasi path uploads tidak tersedia.");
    }
    List<UploadRoot> roots = new ArrayList<>(4);
    roots.add(
        new UploadRoot(
            BackupConstants.UPLOAD_ZIP_ROOT_NASABAH,
            toAbsoluteNormalized(properties.getFileStoragePathNasabah(), "nasabah")));
    roots.add(
        new UploadRoot(
            BackupConstants.UPLOAD_ZIP_ROOT_AGUNAN,
            toAbsoluteNormalized(properties.getFileStoragePathAgunan(), "agunan")));
    roots.add(
        new UploadRoot(
            BackupConstants.UPLOAD_ZIP_ROOT_AVATAR,
            toAbsoluteNormalized(properties.getFileStoragePathAvatar(), "avatar")));
    roots.add(
        new UploadRoot(
            BackupConstants.UPLOAD_ZIP_ROOT_COMPANY,
            toAbsoluteNormalized(properties.getFileStoragePathCompany(), "company")));
    return List.copyOf(roots);
  }

  private static Path toAbsoluteNormalized(String configuredPath, String label) {
    if (configuredPath == null || configuredPath.isBlank()) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Path uploads " + label + " tidak dikonfigurasi. Periksa FILE_STORAGE_PATH_*.");
    }
    return Paths.get(configuredPath.trim()).toAbsolutePath().normalize();
  }

  static void writeZip(OutputStream out, List<UploadRoot> roots) throws IOException {
    // Jangan close underlying stream (sama seperti dumpTo): finish() menulis central directory.
    ZipOutputStream zip = new ZipOutputStream(out);
    for (UploadRoot root : roots) {
      addRootToZip(zip, root);
    }
    zip.finish();
    zip.flush();
  }

  private static void addRootToZip(ZipOutputStream zip, UploadRoot root) throws IOException {
    Path dir = root.path();
    if (!Files.exists(dir)) {
      // Folder belum ada / kosong secara praktis — OK, lewati.
      return;
    }
    if (!Files.isDirectory(dir)) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Path uploads "
              + root.entryName()
              + " bukan folder. Periksa konfigurasi FILE_STORAGE_PATH_*.");
    }

    Files.walkFileTree(
        dir,
        new SimpleFileVisitor<>() {
          @Override
          public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attrs)
              throws IOException {
            if (directory.equals(dir)) {
              return FileVisitResult.CONTINUE;
            }
            String entryName = toZipEntryName(root, directory, true);
            if (entryName != null) {
              zip.putNextEntry(new ZipEntry(entryName));
              zip.closeEntry();
            }
            return FileVisitResult.CONTINUE;
          }

          @Override
          public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
            String entryName = toZipEntryName(root, file, false);
            if (entryName == null) {
              return FileVisitResult.CONTINUE;
            }
            zip.putNextEntry(new ZipEntry(entryName));
            Files.copy(file, zip);
            zip.closeEntry();
            return FileVisitResult.CONTINUE;
          }

          @Override
          public FileVisitResult visitFileFailed(Path file, IOException exc) {
            throw new ApiException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Gagal membaca file uploads saat membuat zip ("
                    + root.entryName()
                    + "): "
                    + safeMessage(exc));
          }
        });
  }

  /**
   * Relatif ke root disk → {@code nasabah/...} (forward slash). Menolak path di luar root.
   *
   * @return null jika path tidak valid untuk di-zip
   */
  static String toZipEntryName(UploadRoot root, Path absolutePath, boolean directory) {
    Path normalized = absolutePath.toAbsolutePath().normalize();
    if (!normalized.startsWith(root.path())) {
      return null;
    }
    Path relative = root.path().relativize(normalized);
    if (relative.getNameCount() == 0 || relative.toString().isBlank()) {
      return null;
    }
    StringBuilder sb = new StringBuilder(root.entryName());
    for (Path part : relative) {
      String name = part.toString();
      if (name.isBlank() || ".".equals(name) || "..".equals(name)) {
        return null;
      }
      sb.append('/').append(name);
    }
    if (directory) {
      sb.append('/');
    }
    return sb.toString();
  }

  /** Validasi token konfirmasi restore (harus persis {@code RESTORE}). */
  static void requireRestoreConfirmToken(String confirmToken) {
    if (!BackupConstants.RESTORE_CONFIRM_TOKEN.equals(confirmToken)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Konfirmasi restore tidak valid. Ketik persis RESTORE untuk melanjutkan.");
    }
  }

  /** Validasi nama file unggahan harus berakhiran {@code .zip}. */
  static void requireZipFilename(String originalFilename) {
    if (!isZipFilename(originalFilename)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "File restore uploads harus berformat .zip. Unggah arsip uploads yang valid.");
    }
  }

  static boolean isZipFilename(String originalFilename) {
    if (originalFilename == null || originalFilename.isBlank()) {
      return false;
    }
    String name = originalFilename.trim().replace('\\', '/');
    int slash = name.lastIndexOf('/');
    if (slash >= 0) {
      name = name.substring(slash + 1);
    }
    if (name.isBlank() || name.contains("..")) {
      return false;
    }
    return name.toLowerCase(Locale.ROOT).endsWith(BackupConstants.ZIP_EXTENSION);
  }

  static void unpackZipToStaging(InputStream zip, Path staging) throws IOException {
    boolean anyEntry = false;
    Set<String> seenRoots = new HashSet<>();

    try (ZipInputStream zin = new ZipInputStream(zip)) {
      ZipEntry entry;
      while ((entry = zin.getNextEntry()) != null) {
        anyEntry = true;
        String normalized = normalizeZipEntryName(entry.getName());
        if (normalized == null) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Struktur zip uploads tidak valid (nama entri berbahaya atau kosong).");
        }

        String top = topLevelName(normalized);
        if (!KNOWN_ZIP_ROOTS.contains(top)) {
          // Abaikan entri di luar empat root (mis. audit) — tidak di-restore.
          zin.closeEntry();
          continue;
        }
        seenRoots.add(top);

        Path dest = staging.resolve(normalized).normalize();
        if (!dest.startsWith(staging)) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Struktur zip uploads tidak valid (path traversal ditolak).");
        }

        if (entry.isDirectory() || normalized.endsWith("/")) {
          Files.createDirectories(dest);
        } else {
          Path parent = dest.getParent();
          if (parent != null) {
            Files.createDirectories(parent);
          }
          Files.copy(zin, dest, StandardCopyOption.REPLACE_EXISTING);
        }
        zin.closeEntry();
      }
    } catch (ZipException ex) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "File zip uploads rusak atau bukan arsip zip yang valid.");
    }

    if (!anyEntry) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "File zip uploads kosong. Unggah arsip uploads yang valid.");
    }
    if (seenRoots.isEmpty()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Struktur zip uploads tidak valid. Arsip harus berisi folder nasabah, agunan, avatar, dan/atau company.");
    }
  }

  static void validateStagingStructure(Path staging) throws IOException {
    boolean anyKnown = false;
    try (var stream = Files.list(staging)) {
      for (Path child : stream.toList()) {
        String name = child.getFileName().toString();
        if (KNOWN_ZIP_ROOTS.contains(name)) {
          if (!Files.isDirectory(child)) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Struktur zip uploads tidak valid: entri " + name + " harus berupa folder.");
          }
          anyKnown = true;
        }
      }
    }
    if (!anyKnown) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Struktur zip uploads tidak valid. Arsip harus berisi folder nasabah, agunan, avatar, dan/atau company.");
    }
  }

  /**
   * Normalisasi nama entri zip: forward slash, tanpa leading slash, tanpa {@code .}/{@code ..}.
   *
   * @return path relatif aman, atau null jika ditolak
   */
  static String normalizeZipEntryName(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    String name = raw.replace('\\', '/').trim();
    while (name.startsWith("/")) {
      name = name.substring(1);
    }
    if (name.isBlank()) {
      return null;
    }
    boolean directory = name.endsWith("/");
    if (directory) {
      name = name.substring(0, name.length() - 1);
    }
    if (name.isBlank()) {
      return null;
    }
    String[] parts = name.split("/");
    StringBuilder sb = new StringBuilder();
    for (String part : parts) {
      if (part.isBlank() || ".".equals(part) || "..".equals(part)) {
        return null;
      }
      if (sb.length() > 0) {
        sb.append('/');
      }
      sb.append(part);
    }
    if (directory) {
      sb.append('/');
    }
    return sb.toString();
  }

  private static String topLevelName(String normalizedEntry) {
    String name = normalizedEntry.endsWith("/")
        ? normalizedEntry.substring(0, normalizedEntry.length() - 1)
        : normalizedEntry;
    int slash = name.indexOf('/');
    return slash < 0 ? name : name.substring(0, slash);
  }

  private static void ensureLiveRootIsDirectoryOrAbsent(UploadRoot root) {
    Path live = root.path();
    if (Files.exists(live) && !Files.isDirectory(live)) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Path uploads "
              + root.entryName()
              + " bukan folder. Periksa konfigurasi FILE_STORAGE_PATH_*.");
    }
  }

  /**
   * Ganti isi root live dengan isi staged (kosong jika staged tidak ada): siapkan folder baru di
   * parent yang sama, tukar nama, hapus yang lama. Root di luar keempat target tidak disentuh.
   */
  static void replaceRootAtomically(Path liveRoot, Path stagedRoot) throws IOException {
    Path parent = liveRoot.getParent();
    if (parent == null) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Path uploads tidak valid (tidak ada folder induk).");
    }
    Files.createDirectories(parent);

    Path prepared = Files.createTempDirectory(parent, liveRoot.getFileName().toString() + "-new-");
    Path backup = null;
    try {
      if (Files.isDirectory(stagedRoot)) {
        copyDirectoryContents(stagedRoot, prepared);
      }

      if (Files.exists(liveRoot)) {
        backup = parent.resolve(liveRoot.getFileName().toString() + ".motokredit-restore-old");
        deleteRecursivelyQuietly(backup);
        Files.move(liveRoot, backup);
      }

      try {
        Files.move(prepared, liveRoot);
        prepared = null;
        if (backup != null) {
          deleteRecursivelyQuietly(backup);
          backup = null;
        }
      } catch (IOException moveEx) {
        if (backup != null && Files.exists(backup) && !Files.exists(liveRoot)) {
          try {
            Files.move(backup, liveRoot);
          } catch (IOException ignored) {
            // biarkan error asli naik; folder *.motokredit-restore-old mungkin perlu recovery manual
          }
        }
        throw moveEx;
      }
    } finally {
      if (prepared != null) {
        deleteRecursivelyQuietly(prepared);
      }
    }
  }

  static void copyDirectoryContents(Path source, Path dest) throws IOException {
    Files.walkFileTree(
        source,
        new SimpleFileVisitor<>() {
          @Override
          public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attrs)
              throws IOException {
            Path relative = source.relativize(directory);
            Path target = relative.toString().isBlank() ? dest : dest.resolve(relative);
            Files.createDirectories(target);
            return FileVisitResult.CONTINUE;
          }

          @Override
          public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
            Path relative = source.relativize(file);
            Path target = dest.resolve(relative);
            Path parent = target.getParent();
            if (parent != null) {
              Files.createDirectories(parent);
            }
            Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
            return FileVisitResult.CONTINUE;
          }
        });
  }

  static ApiException mapZipFailure(IOException ex) {
    String msg = safeMessage(ex).toLowerCase(Locale.ROOT);
    if (msg.contains("no space left")
        || msg.contains("disk full")
        || msg.contains("not enough space")) {
      return new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Gagal membuat backup uploads: ruang disk tidak cukup.");
    }
    if (msg.contains("permission denied") || msg.contains("access is denied")) {
      return new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Gagal membuat backup uploads. Periksa izin baca folder uploads.");
    }
    return new ApiException(
        HttpStatus.INTERNAL_SERVER_ERROR,
        "Gagal membuat backup uploads (zip): " + safeMessage(ex));
  }

  static ApiException mapRestoreFailure(IOException ex) {
    String msg = safeMessage(ex).toLowerCase(Locale.ROOT);
    if (msg.contains("no space left")
        || msg.contains("disk full")
        || msg.contains("not enough space")) {
      return new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Gagal restore uploads: ruang disk tidak cukup.");
    }
    if (msg.contains("permission denied") || msg.contains("access is denied")) {
      return new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Gagal restore uploads. Periksa izin tulis folder uploads.");
    }
    return new ApiException(
        HttpStatus.INTERNAL_SERVER_ERROR, "Gagal restore uploads: " + safeMessage(ex));
  }

  private static void deleteRecursivelyQuietly(Path path) {
    if (path == null || !Files.exists(path)) {
      return;
    }
    try {
      Files.walkFileTree(
          path,
          new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs)
                throws IOException {
              Files.deleteIfExists(file);
              return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc)
                throws IOException {
              Files.deleteIfExists(dir);
              return FileVisitResult.CONTINUE;
            }
          });
    } catch (IOException ignored) {
      // best-effort cleanup
    }
  }

  private static String safeMessage(Throwable ex) {
    String m = ex.getMessage();
    return m == null || m.isBlank() ? ex.getClass().getSimpleName() : m;
  }

  /** Satu root uploads: nama entri di zip + path absolut di disk. */
  record UploadRoot(String entryName, Path path) {}
}
