package com.motokredit.backup.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.audit.SecurityAuditEventTypes;
import com.motokredit.auth.audit.SecurityAuditService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.backup.BackupFilenames;
import com.motokredit.backup.service.BackupFeatureGate;
import com.motokredit.backup.service.DatabaseBackupService;
import com.motokredit.backup.service.UploadsBackupService;
import com.motokredit.backup.web.dto.AutoBackupItemDto;
import com.motokredit.backup.web.dto.AutoBackupListResponse;
import com.motokredit.backup.web.dto.BackupRestoreResponse;
import com.motokredit.common.web.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
@RequestMapping("/api/backup")
public class BackupController {

  private final MenuAccessService menuAccessService;
  private final BackupFeatureGate backupFeatureGate;
  private final DatabaseBackupService databaseBackupService;
  private final UploadsBackupService uploadsBackupService;
  private final SecurityAuditService securityAuditService;

  public BackupController(
      MenuAccessService menuAccessService,
      BackupFeatureGate backupFeatureGate,
      DatabaseBackupService databaseBackupService,
      UploadsBackupService uploadsBackupService,
      SecurityAuditService securityAuditService) {
    this.menuAccessService = menuAccessService;
    this.backupFeatureGate = backupFeatureGate;
    this.databaseBackupService = databaseBackupService;
    this.uploadsBackupService = uploadsBackupService;
    this.securityAuditService = securityAuditService;
  }

  @GetMapping("/database")
  public ResponseEntity<StreamingResponseBody> downloadDatabaseGet(
      @AuthenticationPrincipal AppUserDetails principal) {
    return downloadDatabase(principal);
  }

  @PostMapping("/database")
  public ResponseEntity<StreamingResponseBody> downloadDatabasePost(
      @AuthenticationPrincipal AppUserDetails principal) {
    return downloadDatabase(principal);
  }

  @PostMapping(value = "/database/restore", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<BackupRestoreResponse> restoreDatabase(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestPart("file") MultipartFile file,
      @RequestParam("confirmToken") String confirmToken,
      HttpServletRequest request,
      HttpServletResponse response) {
    UserAccount user = requirePrincipal(principal);
    backupFeatureGate.requireBackupFeatureAllowed();
    menuAccessService.requireMenu(user, MenuCodes.BACKUP_RESTORE_DATABASE);
    requireUploadedFile(file, "File dump SQL wajib diunggah untuk restore database.");

    try (InputStream in = file.getInputStream()) {
      databaseBackupService.restoreFrom(in, file.getOriginalFilename(), confirmToken);
    } catch (IOException ex) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Gagal membaca file dump SQL yang diunggah. Coba unggah ulang.");
    }

    securityAuditService.record(
        SecurityAuditEventTypes.RESTORE_DATABASE,
        user,
        user,
        "Restore database dari " + safeFilename(file.getOriginalFilename()));
    forceLogoutCurrentRequest(request, response);

    return ResponseEntity.ok(
        new BackupRestoreResponse(
            "Restore database berhasil. Silakan login kembali.", true));
  }

  @GetMapping("/database/auto")
  public ResponseEntity<AutoBackupListResponse> listAutoBackups(
      @AuthenticationPrincipal AppUserDetails principal) {
    UserAccount user = requirePrincipal(principal);
    backupFeatureGate.requireBackupFeatureAllowed();
    menuAccessService.requireMenu(user, MenuCodes.BACKUP_DATABASE);

    List<AutoBackupItemDto> items =
        databaseBackupService.listAutoBackups().stream()
            .map(
                e ->
                    new AutoBackupItemDto(
                        e.filename(), e.sizeBytes(), e.lastModifiedEpochMs()))
            .toList();
    return ResponseEntity.ok(new AutoBackupListResponse(items));
  }

  @GetMapping("/database/auto/{filename}")
  public ResponseEntity<Resource> downloadAutoBackup(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable("filename") String filename) {
    UserAccount user = requirePrincipal(principal);
    backupFeatureGate.requireBackupFeatureAllowed();
    menuAccessService.requireMenu(user, MenuCodes.BACKUP_DATABASE);

    Path file = databaseBackupService.resolveAutoBackupFile(filename);
    String safeName = file.getFileName().toString();
    securityAuditService.record(
        SecurityAuditEventTypes.BACKUP_AUTO_DOWNLOAD,
        user,
        user,
        "Unduh auto-backup " + safeName);

    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition(safeName))
        .contentType(MediaType.APPLICATION_OCTET_STREAM)
        .contentLength(fileSizeOrZero(file))
        .body(new FileSystemResource(file));
  }

  @GetMapping("/uploads")
  public ResponseEntity<StreamingResponseBody> downloadUploadsGet(
      @AuthenticationPrincipal AppUserDetails principal) {
    return downloadUploads(principal);
  }

  @PostMapping("/uploads")
  public ResponseEntity<StreamingResponseBody> downloadUploadsPost(
      @AuthenticationPrincipal AppUserDetails principal) {
    return downloadUploads(principal);
  }

  @PostMapping(value = "/uploads/restore", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<BackupRestoreResponse> restoreUploads(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestPart("file") MultipartFile file,
      @RequestParam("confirmToken") String confirmToken) {
    UserAccount user = requirePrincipal(principal);
    backupFeatureGate.requireBackupFeatureAllowed();
    menuAccessService.requireMenu(user, MenuCodes.BACKUP_RESTORE_UPLOADS);
    requireUploadedFile(file, "File zip uploads wajib diunggah untuk restore.");

    try (InputStream in = file.getInputStream()) {
      uploadsBackupService.restoreFromZip(in, file.getOriginalFilename(), confirmToken);
    } catch (IOException ex) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "Gagal membaca file zip yang diunggah. Coba unggah ulang.");
    }

    securityAuditService.record(
        SecurityAuditEventTypes.RESTORE_UPLOADS,
        user,
        user,
        "Restore uploads dari " + safeFilename(file.getOriginalFilename()));

    return ResponseEntity.ok(
        new BackupRestoreResponse("Restore uploads berhasil.", false));
  }

  private ResponseEntity<StreamingResponseBody> downloadDatabase(AppUserDetails principal) {
    UserAccount user = requirePrincipal(principal);
    backupFeatureGate.requireBackupFeatureAllowed();
    menuAccessService.requireMenu(user, MenuCodes.BACKUP_DATABASE);

    String filename = BackupFilenames.manualDatabaseSql(LocalDateTime.now());
    StreamingResponseBody body =
        out -> {
          databaseBackupService.dumpTo(out);
          securityAuditService.record(
              SecurityAuditEventTypes.BACKUP_DATABASE,
              user,
              user,
              "Backup database manual " + filename);
        };

    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition(filename))
        .contentType(MediaType.APPLICATION_OCTET_STREAM)
        .body(body);
  }

  private ResponseEntity<StreamingResponseBody> downloadUploads(AppUserDetails principal) {
    UserAccount user = requirePrincipal(principal);
    backupFeatureGate.requireBackupFeatureAllowed();
    menuAccessService.requireMenu(user, MenuCodes.BACKUP_UPLOADS);

    String filename = BackupFilenames.uploadsZip(LocalDateTime.now());
    StreamingResponseBody body =
        out -> {
          uploadsBackupService.zipTo(out);
          securityAuditService.record(
              SecurityAuditEventTypes.BACKUP_UPLOADS,
              user,
              user,
              "Backup uploads manual " + filename);
        };

    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition(filename))
        .contentType(MediaType.parseMediaType("application/zip"))
        .body(body);
  }

  private static UserAccount requirePrincipal(AppUserDetails principal) {
    if (principal == null || principal.getUser() == null) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Belum login atau sesi berakhir");
    }
    return principal.getUser();
  }

  private static void requireUploadedFile(MultipartFile file, String missingMessage) {
    if (file == null || file.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, missingMessage);
    }
  }

  private static void forceLogoutCurrentRequest(
      HttpServletRequest request, HttpServletResponse response) {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication != null) {
      new SecurityContextLogoutHandler().logout(request, response, authentication);
      return;
    }
    HttpSession session = request.getSession(false);
    if (session != null) {
      try {
        session.invalidate();
      } catch (IllegalStateException ignored) {
        // sudah di-invalidate oleh session tracker
      }
    }
    SecurityContextHolder.clearContext();
  }

  private static String contentDisposition(String filename) {
    return "attachment; filename=\"" + filename + "\"";
  }

  private static String safeFilename(String originalFilename) {
    if (originalFilename == null || originalFilename.isBlank()) {
      return "(tanpa-nama)";
    }
    String name = originalFilename.trim().replace('\\', '/');
    int slash = name.lastIndexOf('/');
    if (slash >= 0) {
      name = name.substring(slash + 1);
    }
    return name.isBlank() ? "(tanpa-nama)" : name;
  }

  private static long fileSizeOrZero(Path file) {
    try {
      return Files.size(file);
    } catch (IOException ex) {
      return 0L;
    }
  }
}
