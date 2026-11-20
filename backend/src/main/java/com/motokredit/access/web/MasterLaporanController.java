package com.motokredit.access.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.access.service.UserAdminService;
import com.motokredit.access.web.dto.UserDetailResponse;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Master → Master Laporan — SA only (Cabang §17 / PHASE 15.2). */
@RestController
@RequestMapping("/api/master/laporan")
public class MasterLaporanController {

  private final LaporanScopeService laporanScopeService;
  private final UserAdminService userAdminService;
  private final UserAccountRepository userAccountRepository;
  private final MenuAccessService menuAccessService;

  public MasterLaporanController(
      LaporanScopeService laporanScopeService,
      UserAdminService userAdminService,
      UserAccountRepository userAccountRepository,
      MenuAccessService menuAccessService) {
    this.laporanScopeService = laporanScopeService;
    this.userAdminService = userAdminService;
    this.userAccountRepository = userAccountRepository;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/users")
  public ResponseEntity<List<UserDetailResponse>> listUsers(
      @AuthenticationPrincipal AppUserDetails principal) {
    requireSa(principal);
    return ResponseEntity.ok(userAdminService.listUsers(null, null, null));
  }

  @GetMapping("/users/{id}/scope")
  public ResponseEntity<ScopeResponse> getScope(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable("id") Long id) {
    requireSa(principal);
    UserAccount target = requireUser(id);
    List<String> scope = laporanScopeService.resolveScope(target);
    return ResponseEntity.ok(
        new ScopeResponse(id, scope, laporanScopeService.hasKonsol000(target)));
  }

  @PutMapping("/users/{id}/scope")
  public ResponseEntity<ScopeMutationResponse> replaceScope(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable("id") Long id,
      @RequestBody ScopeReplaceRequest request) {
    requireSa(principal);
    List<String> scope =
        laporanScopeService.replaceScope(id, request == null ? null : request.kodeCabang());
    UserAccount target = requireUser(id);
    UserDetailResponse user = userAdminService.getUser(id);
    return ResponseEntity.ok(
        new ScopeMutationResponse(
            "Scope Master Laporan disimpan",
            user,
            scope,
            laporanScopeService.hasKonsol000(target)));
  }

  private UserAccount requireUser(Long id) {
    return userAccountRepository
        .findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User tidak ditemukan"));
  }

  private void requireSa(AppUserDetails principal) {
    if (principal == null || principal.getUser() == null) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Belum login atau sesi berakhir");
    }
    if (!principal.getUser().isSa()) {
      throw new ApiException(
          HttpStatus.FORBIDDEN, "Hanya Super Admin yang boleh mengatur Master Laporan");
    }
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_LAPORAN);
  }

  public record ScopeReplaceRequest(List<String> kodeCabang) {}

  public record ScopeResponse(Long userId, List<String> kodeCabang, boolean hasKonsol000) {}

  public record ScopeMutationResponse(
      String message, UserDetailResponse user, List<String> kodeCabang, boolean hasKonsol000) {}
}
