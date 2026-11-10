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
import java.util.zip.ZipOutputStream;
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
  void restoreRejectsWrongConfirmToken() {
    byte[] zipBytes = minimalValidUploadsZip();

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.restoreFromZip(
                    new ByteArrayInputStream(zipBytes), "uploads.zip", "restore"));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().contains("Ketik persis RESTORE"));
  }

  @Test
  void restoreRejectsNullConfirmToken() {
    byte[] zipBytes = minimalValidUploadsZip();

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.restoreFromZip(
                    new ByteArrayInputStream(zipBytes), "uploads.zip", null));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().contains("Konfirmasi restore tidak valid"));
  }

  @Test
  void restoreRejectsNonZipFilename() {
    byte[] zipBytes = minimalValidUploadsZip();

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.restoreFromZip(
                    new ByteArrayInputStream(zipBytes),
                    "uploads.sql",
                    BackupConstants.RESTORE_CONFIRM_TOKEN));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().contains(".zip"));
  }

  @Test
  void restoreRejectsBlankFilename() {
    byte[] zipBytes = minimalValidUploadsZip();

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.restoreFromZip(
                    new ByteArrayInputStream(zipBytes),
                    "  ",
                    BackupConstants.RESTORE_CONFIRM_TOKEN));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
  }

  @Test
  void restoreReplacesFourRootsAndLeavesAuditUntouched() throws Exception {
    Files.writeString(nasabah.resolve("old-nasabah.txt"), "lama-nasabah");
    Files.writeString(agunan.resolve("old-agunan.txt"), "lama-agunan");
    Files.writeString(avatar.resolve("old-avatar.txt"), "lama-avatar");
    Files.writeString(company.resolve("old-company.txt"), "lama-company");
    String auditBefore = Files.readString(audit.resolve("should-not-appear.log"));

    byte[] zipBytes =
        buildZip(
            entry("nasabah/baru.txt", "baru-nasabah"),
            entry("agunan/42/foto.jpg", "foto-baru"),
            entry("avatar/user.png", "avatar-baru"),
            entry("company/logo.png", "logo-baru"),
            entry("audit/should-be-ignored.log", "jangan-tulis"));

    service.restoreFromZip(
        new ByteArrayInputStream(zipBytes),
        "xentrix-uploads-20260101-120000.zip",
        BackupConstants.RESTORE_CONFIRM_TOKEN);

    assertEquals("baru-nasabah", Files.readString(nasabah.resolve("baru.txt")));
    assertFalse(Files.exists(nasabah.resolve("old-nasabah.txt")));
    assertEquals("foto-baru", Files.readString(agunan.resolve("42").resolve("foto.jpg")));
    assertFalse(Files.exists(agunan.resolve("old-agunan.txt")));
    assertEquals("avatar-baru", Files.readString(avatar.resolve("user.png")));
    assertFalse(Files.exists(avatar.resolve("old-avatar.txt")));
    assertEquals("logo-baru", Files.readString(company.resolve("logo.png")));
    assertFalse(Files.exists(company.resolve("old-company.txt")));

    assertEquals(auditBefore, Files.readString(audit.resolve("should-not-appear.log")));
    assertFalse(Files.exists(audit.resolve("should-be-ignored.log")));
  }

  @Test
  void restoreClearsRootMissingFromZip() throws Exception {
    Files.writeString(nasabah.resolve("keep-me-replaced.txt"), "lama");
    Files.writeString(avatar.resolve("will-be-cleared.txt"), "lama-avatar");

    byte[] zipBytes = buildZip(entry("nasabah/only.txt", "hanya-nasabah"));

    service.restoreFromZip(
        new ByteArrayInputStream(zipBytes),
        "partial.zip",
        BackupConstants.RESTORE_CONFIRM_TOKEN);

    assertEquals("hanya-nasabah", Files.readString(nasabah.resolve("only.txt")));
    assertFalse(Files.exists(nasabah.resolve("keep-me-replaced.txt")));
    assertTrue(Files.isDirectory(avatar));
    assertFalse(Files.exists(avatar.resolve("will-be-cleared.txt")));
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
          assertEquals(
              new String(payload, StandardCharsets.UTF_8),
              new String(zin.readAllBytes(), StandardCharsets.UTF_8));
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

  private static byte[] minimalValidUploadsZip() {
    return buildZip(entry("nasabah/a.txt", "x"));
  }

  private record ZipSpec(String name, String content) {}

  private static ZipSpec entry(String name, String content) {
    return new ZipSpec(name, content);
  }

  private static byte[] buildZip(ZipSpec... entries) {
    try {
      ByteArrayOutputStream sink = new ByteArrayOutputStream();
      try (ZipOutputStream zout = new ZipOutputStream(sink)) {
        for (ZipSpec spec : entries) {
          zout.putNextEntry(new ZipEntry(spec.name()));
          zout.write(spec.content().getBytes(StandardCharsets.UTF_8));
          zout.closeEntry();
        }
      }
      return sink.toByteArray();
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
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
