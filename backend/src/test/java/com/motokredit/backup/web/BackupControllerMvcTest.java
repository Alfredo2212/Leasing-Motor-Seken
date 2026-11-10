package com.motokredit.backup.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.MenuLabels;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.audit.SecurityAuditEventTypes;
import com.motokredit.auth.audit.SecurityAuditService;
import com.motokredit.auth.domain.AccountStatus;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.backup.BackupConstants;
import com.motokredit.backup.service.BackupFeatureGate;
import com.motokredit.backup.service.DatabaseBackupService;
import com.motokredit.backup.service.UploadsBackupService;
import com.motokredit.common.web.ApiException;
import com.motokredit.common.web.ApiExceptionHandler;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class BackupControllerMvcTest {

  @Mock private MenuAccessService menuAccessService;
  @Mock private BackupFeatureGate backupFeatureGate;
  @Mock private DatabaseBackupService databaseBackupService;
  @Mock private UploadsBackupService uploadsBackupService;
  @Mock private SecurityAuditService securityAuditService;

  private MockMvc mockMvc;
  private UserAccount user;
  private Authentication authentication;

  @BeforeEach
  void setUp() {
    user = new UserAccount();
    ReflectionTestUtils.setField(user, "id", 7L);
    user.setUsername("ops");
    user.setPasswordHash("hash");
    user.setFullName("Ops");
    user.setAccountStatus(AccountStatus.ACTIVE);
    AppUserDetails principal = new AppUserDetails(user);
    authentication =
        new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

    BackupController controller =
        new BackupController(
            menuAccessService,
            backupFeatureGate,
            databaseBackupService,
            uploadsBackupService,
            securityAuditService);
    mockMvc =
        MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(new ApiExceptionHandler())
            .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
            .build();
  }

  @AfterEach
  void clearSecurity() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void databaseDownloadUnauthorizedWithoutPrincipal() throws Exception {
    mockMvc
        .perform(get("/api/backup/database"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.message").value("Belum login atau sesi berakhir"));

    verifyNoInteractions(backupFeatureGate, menuAccessService, databaseBackupService);
  }

  @Test
  void databaseDownloadForbiddenWithoutMenu() throws Exception {
    doThrow(
            new ApiException(
                HttpStatus.FORBIDDEN,
                "Anda tidak memiliki akses menu "
                    + MenuLabels.labelOf(MenuCodes.BACKUP_DATABASE)))
        .when(menuAccessService)
        .requireMenu(user, MenuCodes.BACKUP_DATABASE);

    mockMvc
        .perform(withAuth(get("/api/backup/database")))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Backup")));

    verify(backupFeatureGate).requireBackupFeatureAllowed();
    verifyNoInteractions(databaseBackupService);
  }

  @Test
  void databaseDownloadBlockedWhenLicenseNotUnlocked() throws Exception {
    doThrow(new ApiException(HttpStatus.FORBIDDEN, BackupFeatureGate.BLOCKED_MESSAGE))
        .when(backupFeatureGate)
        .requireBackupFeatureAllowed();

    mockMvc
        .perform(withAuth(post("/api/backup/database")))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.message").value(BackupFeatureGate.BLOCKED_MESSAGE));

    verify(menuAccessService, never()).requireMenu(any(), anyString());
    verifyNoInteractions(databaseBackupService);
  }

  @Test
  void databaseDownloadStreamsAttachment() throws Exception {
    doAnswer(
            invocation -> {
              java.io.OutputStream out = invocation.getArgument(0);
              out.write("-- dump\n".getBytes(StandardCharsets.UTF_8));
              return null;
            })
        .when(databaseBackupService)
        .dumpTo(any());

    mockMvc
        .perform(withAuth(get("/api/backup/database")))
        .andExpect(status().isOk())
        .andExpect(
            header()
                .string(
                    "Content-Disposition",
                    org.hamcrest.Matchers.startsWith("attachment; filename=\"xentrix-database-")));

    verify(menuAccessService).requireMenu(user, MenuCodes.BACKUP_DATABASE);
    verify(securityAuditService)
        .record(eq(SecurityAuditEventTypes.BACKUP_DATABASE), eq(user), eq(user), anyString());
  }

  @Test
  void databaseRestoreRequiresConfirmToken() throws Exception {
    doThrow(
            new ApiException(
                HttpStatus.BAD_REQUEST,
                "Konfirmasi restore tidak valid. Ketik persis RESTORE untuk melanjutkan."))
        .when(databaseBackupService)
        .restoreFrom(any(), anyString(), eq("SALAH"));

    MockMultipartFile file =
        new MockMultipartFile(
            "file", "dump.sql", "application/sql", "-- dump\n".getBytes(StandardCharsets.UTF_8));

    mockMvc
        .perform(
            withAuth(
                multipart("/api/backup/database/restore")
                    .file(file)
                    .param("confirmToken", "SALAH")
                    .contentType(MediaType.MULTIPART_FORM_DATA)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("RESTORE")));

    verify(menuAccessService).requireMenu(user, MenuCodes.BACKUP_RESTORE_DATABASE);
    verify(securityAuditService, never())
        .record(eq(SecurityAuditEventTypes.RESTORE_DATABASE), any(), any(), anyString());
  }

  @Test
  void databaseRestoreSuccessForcesLogoutPayload() throws Exception {
    MockMultipartFile file =
        new MockMultipartFile(
            "file", "dump.sql", "application/sql", "-- dump\n".getBytes(StandardCharsets.UTF_8));

    mockMvc
        .perform(
            withAuth(
                multipart("/api/backup/database/restore")
                    .file(file)
                    .param("confirmToken", BackupConstants.RESTORE_CONFIRM_TOKEN)
                    .contentType(MediaType.MULTIPART_FORM_DATA)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.forceLogout").value(true))
        .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("login kembali")));

    verify(databaseBackupService)
        .restoreFrom(any(), eq("dump.sql"), eq(BackupConstants.RESTORE_CONFIRM_TOKEN));
    verify(securityAuditService)
        .record(eq(SecurityAuditEventTypes.RESTORE_DATABASE), eq(user), eq(user), anyString());
  }

  @Test
  void uploadsRestoreBlockedWithoutMenu() throws Exception {
    doThrow(
            new ApiException(
                HttpStatus.FORBIDDEN,
                "Anda tidak memiliki akses menu "
                    + MenuLabels.labelOf(MenuCodes.BACKUP_RESTORE_UPLOADS)))
        .when(menuAccessService)
        .requireMenu(user, MenuCodes.BACKUP_RESTORE_UPLOADS);

    MockMultipartFile file =
        new MockMultipartFile(
            "file", "u.zip", "application/zip", "PK".getBytes(StandardCharsets.UTF_8));

    mockMvc
        .perform(
            withAuth(
                multipart("/api/backup/uploads/restore")
                    .file(file)
                    .param("confirmToken", BackupConstants.RESTORE_CONFIRM_TOKEN)
                    .contentType(MediaType.MULTIPART_FORM_DATA)))
        .andExpect(status().isForbidden());

    verifyNoInteractions(uploadsBackupService);
  }

  @Test
  void listAutoBackupsRequiresDatabaseMenu() throws Exception {
    when(databaseBackupService.listAutoBackups())
        .thenReturn(
            List.of(
                new DatabaseBackupService.AutoBackupEntry(
                    "backup-sod-20261110-080509.sql", 12L, 1000L)));

    mockMvc
        .perform(withAuth(get("/api/backup/database/auto")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[0].filename").value("backup-sod-20261110-080509.sql"))
        .andExpect(jsonPath("$.items[0].sizeBytes").value(12));

    verify(menuAccessService).requireMenu(user, MenuCodes.BACKUP_DATABASE);
  }

  @Test
  void uploadsDownloadBlockedWhenLicenseNotUnlocked() throws Exception {
    doThrow(new ApiException(HttpStatus.FORBIDDEN, BackupFeatureGate.BLOCKED_MESSAGE))
        .when(backupFeatureGate)
        .requireBackupFeatureAllowed();

    mockMvc
        .perform(withAuth(get("/api/backup/uploads")))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.message").value(BackupFeatureGate.BLOCKED_MESSAGE));

    verifyNoInteractions(uploadsBackupService);
  }

  private MockHttpServletRequestBuilder withAuth(MockHttpServletRequestBuilder builder) {
    return builder.with(signedIn());
  }

  private RequestPostProcessor signedIn() {
    return request -> {
      SecurityContext context = SecurityContextHolder.createEmptyContext();
      context.setAuthentication(authentication);
      SecurityContextHolder.setContext(context);
      return request;
    };
  }
}
