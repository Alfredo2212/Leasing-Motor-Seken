package com.motokredit.backup.service;

import com.motokredit.backup.BackupConstants;
import com.motokredit.backup.service.stub.NotImplementedBackupSupport;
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
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Backup file unggahan ke zip (nasabah, agunan, avatar, company). Folder audit dan database tidak
 * ikut. Restore zip: fase berikutnya.
 */
@Service
public class UploadsBackupServiceImpl implements UploadsBackupService {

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
  public void restoreFromZip(InputStream zip) {
    throw NotImplementedBackupSupport.notImplemented(
        "restore uploads dari zip", "fase restore uploads");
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

  private static String safeMessage(Throwable ex) {
    String m = ex.getMessage();
    return m == null || m.isBlank() ? ex.getClass().getSimpleName() : m;
  }

  /** Satu root uploads: nama entri di zip + path absolut di disk. */
  record UploadRoot(String entryName, Path path) {}
}
