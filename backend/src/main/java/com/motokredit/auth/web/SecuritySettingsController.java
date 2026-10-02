package com.motokredit.auth.web;

import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.auth.security.SecuritySettingService;
import com.motokredit.auth.web.dto.SessionIdleMutationResponse;
import com.motokredit.auth.web.dto.SessionIdleResponse;
import com.motokredit.auth.web.dto.UpdateSessionIdleRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Security settings API. Menu gate: reuse SETTING_USER (same as Pengguna &amp; Akses)
 * — no new SETTING_KEAMANAN menu code to avoid menu-seed scope creep.
 */
@RestController
@RequestMapping("/api/security")
public class SecuritySettingsController {

  private final SecuritySettingService securitySettingService;
  private final MenuAccessService menuAccessService;

  public SecuritySettingsController(
      SecuritySettingService securitySettingService,
      MenuAccessService menuAccessService) {
    this.securitySettingService = securitySettingService;
    this.menuAccessService = menuAccessService;
  }

  /** Readable by any authenticated user (FE idle tracker). */
  @GetMapping("/session")
  public ResponseEntity<SessionIdleResponse> getSession(
      @AuthenticationPrincipal AppUserDetails principal) {
    if (principal == null) {
      return ResponseEntity.status(401).build();
    }
    return ResponseEntity.ok(
        new SessionIdleResponse(securitySettingService.getSessionIdleMinutes()));
  }

  /** Writable by SA or SETTING_USER holders. */
  @PutMapping("/session")
  public ResponseEntity<SessionIdleMutationResponse> updateSession(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdateSessionIdleRequest request) {
    menuAccessService.requireUserAdmin(principal.getUser());
    int minutes = securitySettingService.updateSessionIdleMinutes(request.sessionIdleMinutes());
    return ResponseEntity.ok(new SessionIdleMutationResponse(
        "Pengaturan sesi disimpan.",
        new SessionIdleResponse(minutes)));
  }
}
