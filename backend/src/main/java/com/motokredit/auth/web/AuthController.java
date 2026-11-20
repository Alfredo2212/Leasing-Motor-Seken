package com.motokredit.auth.web;

import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.access.service.UserAdminService;
import com.motokredit.access.service.UserAvatarStorageService;
import com.motokredit.access.web.dto.UserDetailResponse;
import com.motokredit.auth.audit.SecurityAuditEventTypes;
import com.motokredit.auth.audit.SecurityAuditService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.LoginIpThrottle;
import com.motokredit.auth.password.PasswordAuthGuard;
import com.motokredit.auth.password.PasswordCredentialService;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.auth.security.SecuritySettingService;
import com.motokredit.auth.session.UserSessionTracker;
import com.motokredit.auth.web.dto.AuthResponse;
import com.motokredit.auth.web.dto.ChangePasswordRequest;
import com.motokredit.auth.web.dto.LoginRequest;
import com.motokredit.auth.web.dto.MessageResponse;
import com.motokredit.auth.web.dto.UpdateOwnProfileRequest;
import com.motokredit.auth.web.dto.UserResponse;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.common.web.ApiException;
import com.motokredit.common.web.ImageMediaTypes;
import com.motokredit.license.service.LicenseService;
import com.motokredit.license.web.dto.LicenseLockedResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class AuthController {

  private final AuthenticationManager authenticationManager;
  private final SecurityContextRepository securityContextRepository;
  private final MenuAccessService menuAccessService;
  private final HakLimitService hakLimitService;
  private final UserAdminService userAdminService;
  private final UserAvatarStorageService avatarStorageService;
  private final UserAccountRepository userAccountRepository;
  private final PasswordCredentialService passwordCredentialService;
  private final PasswordAuthGuard passwordAuthGuard;
  private final SecurityAuditService securityAuditService;
  private final LoginIpThrottle loginIpThrottle;
  private final UserSessionTracker userSessionTracker;
  private final SecuritySettingService securitySettingService;
  private final LicenseService licenseService;
  private final MasterCabangService masterCabangService;

  public AuthController(
      AuthenticationManager authenticationManager,
      SecurityContextRepository securityContextRepository,
      MenuAccessService menuAccessService,
      HakLimitService hakLimitService,
      UserAdminService userAdminService,
      UserAvatarStorageService avatarStorageService,
      UserAccountRepository userAccountRepository,
      PasswordCredentialService passwordCredentialService,
      PasswordAuthGuard passwordAuthGuard,
      SecurityAuditService securityAuditService,
      LoginIpThrottle loginIpThrottle,
      UserSessionTracker userSessionTracker,
      SecuritySettingService securitySettingService,
      LicenseService licenseService,
      MasterCabangService masterCabangService) {
    this.authenticationManager = authenticationManager;
    this.securityContextRepository = securityContextRepository;
    this.menuAccessService = menuAccessService;
    this.hakLimitService = hakLimitService;
    this.userAdminService = userAdminService;
    this.avatarStorageService = avatarStorageService;
    this.userAccountRepository = userAccountRepository;
    this.passwordCredentialService = passwordCredentialService;
    this.passwordAuthGuard = passwordAuthGuard;
    this.securityAuditService = securityAuditService;
    this.loginIpThrottle = loginIpThrottle;
    this.userSessionTracker = userSessionTracker;
    this.securitySettingService = securitySettingService;
    this.licenseService = licenseService;
    this.masterCabangService = masterCabangService;
  }

  @PostMapping("/auth/login")
  public ResponseEntity<?> login(
      @Valid @RequestBody LoginRequest request,
      HttpServletRequest httpRequest,
      HttpServletResponse httpResponse) {
    if (licenseService.status().loginBlocked()) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).body(LicenseLockedResponse.of());
    }
    loginIpThrottle.checkOrThrow(httpRequest);

    try {
      Authentication authentication = authenticationManager.authenticate(
          new UsernamePasswordAuthenticationToken(request.username(), request.password()));

      AppUserDetails principal = (AppUserDetails) authentication.getPrincipal();
      UserAccount user = reloadUser(principal.getUser().getId());
      enforceAccessWindow(user);
      masterCabangService.assertHomeBranchAllowsLogin(user.getHomeBranch());

      SecurityContext context = SecurityContextHolder.createEmptyContext();
      context.setAuthentication(authentication);
      SecurityContextHolder.setContext(context);
      securityContextRepository.saveContext(context, httpRequest, httpResponse);

      passwordAuthGuard.recordSuccess(user);
      userAdminService.recordLastLogin(user.getId());
      user = reloadUser(user.getId());
      HttpSession session = httpRequest.getSession(false);
      if (session != null) {
        securitySettingService.applyToSession(session);
        userSessionTracker.bind(user.getId(), session);
      }
      securityAuditService.record(
          SecurityAuditEventTypes.LOGIN_SUCCESS, user, user, "Login berhasil");
      licenseService.stampFirstLogin();
      return ResponseEntity.ok(new AuthResponse("Login berhasil", toUserResponse(user)));
    } catch (BadCredentialsException ex) {
      userAccountRepository
          .findByUsername(request.username())
          .ifPresentOrElse(
              existing -> passwordAuthGuard.recordFailure(
                  existing, "Username atau password salah"),
              () -> securityAuditService.recordLoginFail(
                  request.username(), "Username atau password salah"));
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(new MessageResponse("Username atau password salah"));
    } catch (LockedException ex) {
      securityAuditService.recordLoginFail(
          request.username(), PasswordAuthGuard.MSG_ACCOUNT_LOCKED);
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(new MessageResponse(PasswordAuthGuard.MSG_ACCOUNT_LOCKED));
    } catch (DisabledException ex) {
      securityAuditService.recordLoginFail(request.username(), "Akun tidak aktif");
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(new MessageResponse("Akun tidak aktif"));
    }
  }

  @PostMapping("/auth/logout")
  public ResponseEntity<MessageResponse> logout(
      HttpServletRequest request,
      HttpServletResponse response) {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication != null) {
      new SecurityContextLogoutHandler().logout(request, response, authentication);
    } else {
      HttpSession session = request.getSession(false);
      if (session != null) {
        session.invalidate();
      }
      SecurityContextHolder.clearContext();
    }
    return ResponseEntity.ok(new MessageResponse("Logout berhasil"));
  }

  @PostMapping("/auth/change-password")
  public ResponseEntity<MessageResponse> changePassword(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody ChangePasswordRequest request) {
    if (principal == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(new MessageResponse("Belum login atau sesi berakhir"));
    }
    passwordCredentialService.changeOwnPassword(
        principal.getUser(), request.oldPassword(), request.newPassword());
    return ResponseEntity.ok(new MessageResponse("Password berhasil diubah"));
  }

  @GetMapping("/me")
  public ResponseEntity<?> me(@AuthenticationPrincipal AppUserDetails principal) {
    if (principal == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(new MessageResponse("Belum login atau sesi berakhir"));
    }
    UserAccount user = reloadUser(principal.getUser().getId());
    return ResponseEntity.ok(toUserResponse(user));
  }

  @PatchMapping("/me/profile")
  public ResponseEntity<?> updateOwnProfile(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdateOwnProfileRequest request) {
    if (principal == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(new MessageResponse("Belum login atau sesi berakhir"));
    }
    UserAccount saved = userAdminService.updateOwnProfile(principal.getUser().getId(), request);
    return ResponseEntity.ok(new AuthResponse("Profil berhasil diperbarui", toUserResponse(saved)));
  }

  @PostMapping("/me/avatar")
  public ResponseEntity<?> uploadOwnAvatar(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestPart("avatar") MultipartFile avatar) {
    if (principal == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(new MessageResponse("Belum login atau sesi berakhir"));
    }
    UserDetailResponse updated =
        userAdminService.uploadAvatar(principal.getUser().getId(), avatar);
    UserAccount user = reloadUser(updated.id());
    return ResponseEntity.ok(new AuthResponse("Foto profil berhasil diunggah", toUserResponse(user)));
  }

  @GetMapping("/me/avatar")
  public ResponseEntity<Resource> getOwnAvatar(
      @AuthenticationPrincipal AppUserDetails principal) {
    if (principal == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
    String avatarPath = userAdminService.getAvatarPath(principal.getUser().getId());
    if (avatarPath == null || avatarPath.isBlank()) {
      return ResponseEntity.notFound().build();
    }
    Resource resource = avatarStorageService.loadAvatar(avatarPath);
    return ResponseEntity.ok()
        .contentType(ImageMediaTypes.fromPathOrFilename(avatarPath))
        .body(resource);
  }

  private void enforceAccessWindow(UserAccount user) {
    LocalDate today = LocalDate.now();
    if (user.getAccessStartAt() != null && today.isBefore(user.getAccessStartAt())) {
      throw new ApiException(
          HttpStatus.UNAUTHORIZED,
          "Akses belum berlaku. Hubungi Administrator.");
    }
    if (user.getAccessEndAt() != null && today.isAfter(user.getAccessEndAt())) {
      throw new ApiException(
          HttpStatus.UNAUTHORIZED,
          "Masa akses telah berakhir. Hubungi Administrator.");
    }
  }

  private UserAccount reloadUser(Long userId) {
    return userAccountRepository.findById(userId)
        .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Belum login atau sesi berakhir"));
  }

  private UserResponse toUserResponse(UserAccount user) {
    return new UserResponse(
        user.getId(),
        user.getUsername(),
        user.getFullName(),
        user.isSa(),
        user.isActive(),
        user.isMustChangePassword(),
        passwordCredentialService.isPasswordExpired(user),
        passwordCredentialService.passwordDaysLeft(user),
        user.getLastLoginAt(),
        securitySettingService.getSessionIdleMinutes(),
        menuAccessService.resolveMenus(user),
        hakLimitService.resolveHak(user),
        hakLimitService.resolveLimits(user.getId()),
        user.getNik(),
        user.getEmail(),
        user.getPhone(),
        user.getJabatan(),
        user.getDepartemen(),
        user.getRoleLabel(),
        user.getAccountStatus() == null ? null : user.getAccountStatus().name(),
        user.getAccessStartAt(),
        user.getAccessEndAt(),
        user.getAvatarPath() != null && !user.getAvatarPath().isBlank(),
        user.getHomeBranch());
  }
}
