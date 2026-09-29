package com.motokredit.auth.web;

import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.access.service.UserAdminService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.auth.web.dto.AuthResponse;
import com.motokredit.auth.web.dto.LoginRequest;
import com.motokredit.auth.web.dto.MessageResponse;
import com.motokredit.auth.web.dto.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AuthController {

  private final AuthenticationManager authenticationManager;
  private final SecurityContextRepository securityContextRepository;
  private final MenuAccessService menuAccessService;
  private final HakLimitService hakLimitService;
  private final UserAdminService userAdminService;

  public AuthController(
      AuthenticationManager authenticationManager,
      SecurityContextRepository securityContextRepository,
      MenuAccessService menuAccessService,
      HakLimitService hakLimitService,
      UserAdminService userAdminService) {
    this.authenticationManager = authenticationManager;
    this.securityContextRepository = securityContextRepository;
    this.menuAccessService = menuAccessService;
    this.hakLimitService = hakLimitService;
    this.userAdminService = userAdminService;
  }

  @PostMapping("/auth/login")
  public ResponseEntity<?> login(
      @Valid @RequestBody LoginRequest request,
      HttpServletRequest httpRequest,
      HttpServletResponse httpResponse) {
    try {
      Authentication authentication = authenticationManager.authenticate(
          new UsernamePasswordAuthenticationToken(request.username(), request.password()));

      SecurityContext context = SecurityContextHolder.createEmptyContext();
      context.setAuthentication(authentication);
      SecurityContextHolder.setContext(context);
      securityContextRepository.saveContext(context, httpRequest, httpResponse);

      AppUserDetails principal = (AppUserDetails) authentication.getPrincipal();
      userAdminService.recordLastLogin(principal.getUser().getId());
      return ResponseEntity.ok(new AuthResponse("Login berhasil", toUserResponse(principal.getUser())));
    } catch (BadCredentialsException ex) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(new MessageResponse("Username atau password salah"));
    } catch (LockedException ex) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(new MessageResponse("Akun terkunci"));
    } catch (DisabledException ex) {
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

  @GetMapping("/me")
  public ResponseEntity<?> me(@AuthenticationPrincipal AppUserDetails principal) {
    if (principal == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(new MessageResponse("Belum login atau sesi berakhir"));
    }
    return ResponseEntity.ok(toUserResponse(principal.getUser()));
  }

  private UserResponse toUserResponse(UserAccount user) {
    return new UserResponse(
        user.getId(),
        user.getUsername(),
        user.getFullName(),
        user.isSa(),
        user.isActive(),
        menuAccessService.resolveMenus(user),
        hakLimitService.resolveHak(user),
        hakLimitService.resolveLimits(user.getId()));
  }
}
