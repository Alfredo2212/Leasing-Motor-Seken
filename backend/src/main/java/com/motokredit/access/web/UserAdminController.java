package com.motokredit.access.web;

import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.MenuCodes;
import com.motokredit.access.MenuLabels;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.access.service.UserAdminService;
import com.motokredit.access.service.UserAvatarStorageService;
import com.motokredit.access.service.UserExportService;
import com.motokredit.access.web.dto.CreateUserRequest;
import com.motokredit.access.web.dto.MenuCatalogItem;
import com.motokredit.access.web.dto.ReplaceHakRequest;
import com.motokredit.access.web.dto.ReplaceMenusRequest;
import com.motokredit.access.web.dto.UpdateLimitsRequest;
import com.motokredit.access.web.dto.UpdateUserRequest;
import com.motokredit.access.web.dto.UpdateUserStatusRequest;
import com.motokredit.access.web.dto.UserDetailResponse;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.access.web.dto.UserMutationResponse;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.auth.web.dto.MessageResponse;
import com.motokredit.common.web.ImageMediaTypes;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class UserAdminController {

  private final UserAdminService userAdminService;
  private final MenuAccessService menuAccessService;
  private final UserExportService userExportService;
  private final UserAvatarStorageService avatarStorageService;

  public UserAdminController(
      UserAdminService userAdminService,
      MenuAccessService menuAccessService,
      UserExportService userExportService,
      UserAvatarStorageService avatarStorageService) {
    this.userAdminService = userAdminService;
    this.menuAccessService = menuAccessService;
    this.userExportService = userExportService;
    this.avatarStorageService = avatarStorageService;
  }

  @GetMapping("/menus/catalog")
  public ResponseEntity<List<MenuCatalogItem>> catalog(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireUserAdmin(principal.getUser());
    // Pending tidak di checklist — otomatis jika Inbox atau Outbox dipilih.
    List<MenuCatalogItem> items =
        MenuCodes.ASSIGNABLE.stream()
            .filter(code -> !MenuCodes.OTORISASI_PENDING.equals(code))
            .map(code -> new MenuCatalogItem(code, MenuLabels.labelOf(code)))
            .toList();
    return ResponseEntity.ok(items);
  }

  @GetMapping("/menus/edge-catalog")
  public ResponseEntity<List<MenuCatalogItem>> edgeCatalog(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireUserAdmin(principal.getUser());
    List<MenuCatalogItem> items =
        MenuCodes.EDGE_ASSIGNABLE.stream()
            .map(code -> new MenuCatalogItem(code, MenuLabels.labelOf(code)))
            .toList();
    return ResponseEntity.ok(items);
  }

  @GetMapping("/users")
  public ResponseEntity<List<UserDetailResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String role,
      @RequestParam(required = false) String status) {
    menuAccessService.requireUserAdmin(principal.getUser());
    return ResponseEntity.ok(userAdminService.listUsers(q, role, status));
  }

  @GetMapping("/users/export")
  public ResponseEntity<byte[]> export(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(defaultValue = "xlsx") String format,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String role,
      @RequestParam(required = false) String status) {
    menuAccessService.requireUserAdmin(principal.getUser());
    List<UserDetailResponse> users = userAdminService.listUsers(q, role, status);
    if ("pdf".equalsIgnoreCase(format)) {
      byte[] body = userExportService.exportPdf(users);
      return ResponseEntity.ok()
          .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=daftar-pengguna.pdf")
          .contentType(MediaType.APPLICATION_PDF)
          .body(body);
    }
    byte[] body = userExportService.exportXlsx(users);
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=daftar-pengguna.xlsx")
        .contentType(MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
        .body(body);
  }

  @PostMapping("/users")
  public ResponseEntity<UserMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateUserRequest request) {
    menuAccessService.requireUserAdmin(principal.getUser());
    UserDetailResponse created = userAdminService.createUser(request, principal.getUser());
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new UserMutationResponse(
            "Pengguna berhasil dibuat. Password sementara sama dengan username; pengguna wajib mengganti password saat login pertama.",
            created));
  }

  @GetMapping("/users/{id}")
  public ResponseEntity<UserDetailResponse> get(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id) {
    menuAccessService.requireUserAdmin(principal.getUser());
    return ResponseEntity.ok(userAdminService.getUser(id));
  }

  @PutMapping("/users/{id}")
  public ResponseEntity<UserMutationResponse> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @Valid @RequestBody UpdateUserRequest request) {
    menuAccessService.requireUserAdmin(principal.getUser());
    UserDetailResponse updated =
        userAdminService.updateUser(id, request, principal.getUser());
    return ResponseEntity.ok(new UserMutationResponse("Pengguna berhasil diperbarui", updated));
  }

  @PutMapping("/users/{id}/status")
  public ResponseEntity<UserMutationResponse> updateStatus(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @Valid @RequestBody UpdateUserStatusRequest request) {
    menuAccessService.requireUserAdmin(principal.getUser());
    UserDetailResponse updated = userAdminService.updateStatus(id, request.accountStatus());
    return ResponseEntity.ok(new UserMutationResponse("Status pengguna berhasil diperbarui", updated));
  }

  @PostMapping("/users/{id}/reset-password")
  public ResponseEntity<UserMutationResponse> resetPassword(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id) {
    menuAccessService.requireUserAdmin(principal.getUser());
    UserDetailResponse updated = userAdminService.resetPassword(id, principal.getUser());
    return ResponseEntity.ok(new UserMutationResponse(
        "Password direset. Password sementara sama dengan username; pengguna wajib mengganti password. Jika akun terkunci, status diaktifkan otomatis.",
        updated));
  }

  @PostMapping("/users/{id}/unlock")
  public ResponseEntity<UserMutationResponse> unlock(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id) {
    menuAccessService.requireUserAdmin(principal.getUser());
    UserDetailResponse updated = userAdminService.unlockAccount(id, principal.getUser());
    return ResponseEntity.ok(new UserMutationResponse(
        "Akun dibuka. Password sementara sama dengan username; pengguna wajib mengganti password.",
        updated));
  }

  @PostMapping("/users/{id}/reset-face")
  public ResponseEntity<UserMutationResponse> resetFace(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireUserAdmin(principal.getUser());
    UserDetailResponse updated = userAdminService.resetFace(id, principal.getUser());
    return ResponseEntity.ok(
        new UserMutationResponse(
            "Reset wajah dijadwalkan. Setelah push, user harus enroll wajah ulang di Edge.",
            updated));
  }

  @PostMapping("/users/{id}/avatar")
  public ResponseEntity<UserMutationResponse> uploadAvatar(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestPart("avatar") MultipartFile avatar) {
    menuAccessService.requireUserAdmin(principal.getUser());
    UserDetailResponse updated = userAdminService.uploadAvatar(id, avatar);
    return ResponseEntity.ok(new UserMutationResponse("Foto profil berhasil diunggah", updated));
  }

  @GetMapping("/users/{id}/avatar")
  public ResponseEntity<Resource> getAvatar(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id) {
    // Self may load own avatar without admin menu; admins may load any.
    boolean self = principal.getUser().getId().equals(id);
    if (!self) {
      menuAccessService.requireUserAdmin(principal.getUser());
    }
    String avatarPath = userAdminService.getAvatarPath(id);
    if (avatarPath == null || avatarPath.isBlank()) {
      return ResponseEntity.notFound().build();
    }
    Resource resource = avatarStorageService.loadAvatar(avatarPath);
    return ResponseEntity.ok()
        .contentType(ImageMediaTypes.fromPathOrFilename(avatarPath))
        .body(resource);
  }

  @PutMapping("/users/{id}/menus")
  public ResponseEntity<UserMutationResponse> replaceMenus(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody ReplaceMenusRequest request) {
    menuAccessService.requireUserAdmin(principal.getUser());
    UserDetailResponse updated = userAdminService.replaceMenus(id,
        request == null ? List.of() : request.menuCodes());
    return ResponseEntity.ok(new UserMutationResponse("Menu user berhasil diperbarui", updated));
  }

  @PutMapping("/users/{id}/edge-menus")
  public ResponseEntity<UserMutationResponse> replaceEdgeMenus(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody ReplaceMenusRequest request) {
    menuAccessService.requireUserAdmin(principal.getUser());
    UserDetailResponse updated =
        userAdminService.replaceEdgeMenus(id, request == null ? List.of() : request.menuCodes());
    return ResponseEntity.ok(
        new UserMutationResponse("Menu Edge user berhasil diperbarui", updated));
  }

  @GetMapping("/hak-otorisasi/catalog")
  public ResponseEntity<List<MenuCatalogItem>> hakCatalog(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireUserAdmin(principal.getUser());
    List<MenuCatalogItem> items = HakOtorisasiCodes.ALL.stream()
        .map(code -> new MenuCatalogItem(code, HakOtorisasiCodes.labelOf(code)))
        .toList();
    return ResponseEntity.ok(items);
  }

  @PutMapping("/users/{id}/hak")
  public ResponseEntity<UserMutationResponse> replaceHak(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody ReplaceHakRequest request) {
    menuAccessService.requireUserAdmin(principal.getUser());
    UserDetailResponse updated = userAdminService.replaceHak(id,
        request == null ? List.of() : request.hakCodes());
    return ResponseEntity.ok(new UserMutationResponse("HAK OTORISASI berhasil diperbarui", updated));
  }

  @PutMapping("/users/{id}/limits")
  public ResponseEntity<UserMutationResponse> updateLimits(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody UpdateLimitsRequest request) {
    menuAccessService.requireUserAdmin(principal.getUser());
    UserLimitsDto limits =
        new UserLimitsDto(
            request == null ? null : request.limitSetoran(),
            request == null ? null : request.limitPenarikan(),
            request == null ? null : request.limitPemindahbukuan(),
            request == null ? null : request.limitPendapatan(),
            request == null ? null : request.limitBiaya(),
            request == null ? null : request.limitKasKasanah(),
            request == null ? null : request.limitLedger(),
            request == null ? null : request.limitReversal(),
            request == null ? null : request.limitInventaris(),
            request == null ? null : request.limitBdd());
    UserDetailResponse updated = userAdminService.updateLimits(id, limits);
    return ResponseEntity.ok(new UserMutationResponse("Limit user berhasil diperbarui", updated));
  }

  @GetMapping("/stubs/{menuCode}")
  public ResponseEntity<MessageResponse> stubGate(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable String menuCode) {
    menuAccessService.requireMenu(principal.getUser(), menuCode);
    return ResponseEntity.ok(new MessageResponse("Akses menu diizinkan: " + menuCode));
  }

}
