package com.motokredit.backup.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.backup.BackupConstants;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.config.FileStorageProperties;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;

class UploadsBackupServiceImplTest {

  @TempDir Path tempDir;

  private Path nasabah;
  private Path agunan;
  private Path avatar;
  private Path company;
  private Path audit;
  private FileStorageProperties properties;
  private UploadsBackupServiceImpl service;

  @BeforeEach
  void setUp() throws Exception {
    nasabah = tempDir.resolve("uploads").resolve("nasabah");
    agunan = tempDir.resolve("uploads").resolve("agunan");
    avatar = tempDir.resolve("uploads").resolve("avatar");
    company = tempDir.resolve("uploads").resolve("company");
    audit = tempDir.resolve("audit");

    Files.createDirectories(nasabah);
    Files.createDirectories(agunan);
    Files.createDirectories(avatar);
    Files.createDirectories(company);
    Files.createDirectories(audit);
    Files.writeString(audit.resolve("should-not-appear.log"), "secret-audit");

    properties = new FileStorageProperties();
    properties.setFileStoragePathNasabah(nasabah.toString());
    properties.setFileStoragePathAgunan(agunan.toString());
    properties.setFileStoragePathAvatar(avatar.toString());
    properties.setFileStoragePathCompany(company.toString());
    properties.setFileStoragePathAudit(audit.toString());

    service = new UploadsBackupServiceImpl(properties);
  }

  @Test
  void assembleUploadRootsUsesConfiguredPathsAndFixedZipNames() {
    List<UploadsBackupServiceImpl.UploadRoot> roots =
        UploadsBackupServiceImpl.assembleUploadRoots(properties);

    assertEquals(4, roots.size());
    assertEquals(BackupConstants.UPLOAD_ZIP_ROOT_NASABAH, roots.get(0).entryName());
    assertEquals(BackupConstants.UPLOAD_ZIP_ROOT_AGUNAN, roots.get(1).entryName());
    assertEquals(BackupConstants.UPLOAD_ZIP_ROOT_AVATAR, roots.get(2).entryName());
    assertEquals(BackupConstants.UPLOAD_ZIP_ROOT_COMPANY, roots.get(3).entryName());

    assertEquals(nasabah.toAbsolutePath().normalize(), roots.get(0).path());
    assertEquals(agunan.toAbsolutePath().normalize(), roots.get(1).path());
    assertEquals(avatar.toAbsolutePath().normalize(), roots.get(2).path());
    assertEquals(company.toAbsolutePath().normalize(), roots.get(3).path());

    assertFalse(
        roots.stream().anyMatch(r -> r.path().equals(audit.toAbsolutePath().normalize())));
  }

  @Test
  void zipToIncludesFilesFromAllFourRootsAndExcludesAudit() throws Exception {
    Files.writeString(nasabah.resolve("ktp.txt"), "ktp-nasabah");
    Files.createDirectories(agunan.resolve("42"));
    Files.writeString(agunan.resolve("42").resolve("foto.jpg"), "foto-agunan");
    Files.writeString(avatar.resolve("user1.png"), "avatar-bytes");
    Files.writeString(company.resolve("logo.png"), "logo-bytes");

    Set<String> entries = zipEntryNames(service);

    assertTrue(entries.contains("nasabah/ktp.txt"));
    assertTrue(entries.contains("agunan/42/") || entries.contains("agunan/42/foto.jpg"));
    assertTrue(entries.contains("agunan/42/foto.jpg"));
    assertTrue(entries.contains("avatar/user1.png"));
    assertTrue(entries.contains("company/logo.png"));
    assertFalse(entries.stream().anyMatch(e -> e.contains("audit") || e.contains("should-not")));
  }

  @Test
  void zipToAllowsMissingAndEmptyDirectories() throws Exception {
    // hapus dua root; biarkan dua lainnya kosong
    Files.delete(avatar);
    deleteRecursively(company);
    Files.writeString(nasabah.resolve("ada.txt"), "isi");

    Set<String> entries = zipEntryNames(service);

    assertTrue(entries.contains("nasabah/ada.txt"));
    assertFalse(entries.stream().anyMatch(e -> e.startsWith("avatar/")));
    assertFalse(entries.stream().anyMatch(e -> e.startsWith("company/")));
    // agunan ada tapi kosong → tidak wajib ada entri; yang penting tidak error
  }

  @Test
  void zipToRejectsNonDirectoryRoot() throws Exception {
    Path notDir = tempDir.resolve("not-a-dir-agunan");
    Files.writeString(notDir, "bukan-folder");
    properties.setFileStoragePathAgunan(notDir.toString());
    service = new UploadsBackupServiceImpl(properties);

    ApiException ex =
        assertThrows(
            ApiException.class, () -> service.zipTo(new ByteArrayOutputStream()));
    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatus());
    assertTrue(ex.getMessage().contains("bukan folder"));
  }

  @Test
  void zipToRejectsNullStream() {
    ApiException ex = assertThrows(ApiException.class, () -> service.zipTo(null));
    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatus());
    assertTrue(ex.getMessage().contains("tidak valid"));
  }

  @Test
  void assembleRejectsBlankConfiguredPath() {
    properties.setFileStoragePathNasabah("  ");
    ApiException ex =
        assertThrows(
            ApiException.class, () -> UploadsBackupServiceImpl.assembleUploadRoots(properties));
    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatus());
    assertTrue(ex.getMessage().contains("nasabah"));
  }

  @Test
  void toZipEntryNameBuildsForwardSlashPaths() {
    UploadsBackupServiceImpl.UploadRoot root =
        new UploadsBackupServiceImpl.UploadRoot("nasabah", nasabah.toAbsolutePath().normalize());
    Path nested = nasabah.resolve("a").resolve("b.txt");
    assertEquals("nasabah/a/b.txt", UploadsBackupServiceImpl.toZipEntryName(root, nested, false));
    assertEquals(
        "nasabah/a/",
        UploadsBackupServiceImpl.toZipEntryName(root, nasabah.resolve("a"), true));
  }

  @Test
  void restoreFromZipStillNotImplemented() {
    assertThrows(
        UnsupportedOperationException.class,
        () -> service.restoreFromZip(new ByteArrayInputStream(new byte[0])));
  }

  @Test
  void zipEntryContentsMatchSourceFiles() throws Exception {
    byte[] payload = "isi-file-nasabah".getBytes(StandardCharsets.UTF_8);
    Files.write(nasabah.resolve("doc.bin"), payload);

    ByteArrayOutputStream sink = new ByteArrayOutputStream();
    service.zipTo(sink);

    try (ZipInputStream zin = new ZipInputStream(new ByteArrayInputStream(sink.toByteArray()))) {
      ZipEntry entry;
      boolean found = false;
      while ((entry = zin.getNextEntry()) != null) {
        if ("nasabah/doc.bin".equals(entry.getName())) {
          found = true;
          assertEquals(new String(payload, StandardCharsets.UTF_8), new String(zin.readAllBytes(), StandardCharsets.UTF_8));
        }
      }
      assertTrue(found);
    }
  }

  private Set<String> zipEntryNames(UploadsBackupServiceImpl svc) throws Exception {
    ByteArrayOutputStream sink = new ByteArrayOutputStream();
    svc.zipTo(sink);
    Set<String> names = new HashSet<>();
    try (ZipInputStream zin = new ZipInputStream(new ByteArrayInputStream(sink.toByteArray()))) {
      ZipEntry entry;
      while ((entry = zin.getNextEntry()) != null) {
        names.add(entry.getName());
      }
    }
    return names;
  }

  private static void deleteRecursively(Path path) throws Exception {
    if (!Files.exists(path)) {
      return;
    }
    try (var walk = Files.walk(path)) {
      walk.sorted((a, b) -> b.compareTo(a))
          .forEach(
              p -> {
                try {
                  Files.deleteIfExists(p);
                } catch (Exception e) {
                  throw new RuntimeException(e);
                }
              });
    }
  }
}
