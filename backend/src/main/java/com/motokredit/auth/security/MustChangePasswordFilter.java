package com.motokredit.auth.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.PasswordCredentialService;
import com.motokredit.auth.repo.UserAccountRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Phase 3: authenticated users who must change password may only call
 * change-password, logout, and me (flag read).
 */
@Component
public class MustChangePasswordFilter extends OncePerRequestFilter {

  public static final String MSG_MUST_CHANGE =
      "Anda wajib mengganti password sebelum menggunakan aplikasi";

  private static final Set<String> ALLOWED_PATHS = Set.of(
      "/api/me",
      "/api/auth/change-password",
      "/api/auth/logout");

  private final UserAccountRepository userAccountRepository;
  private final PasswordCredentialService passwordCredentialService;
  private final ObjectMapper objectMapper;

  public MustChangePasswordFilter(
      UserAccountRepository userAccountRepository,
      PasswordCredentialService passwordCredentialService,
      ObjectMapper objectMapper) {
    this.userAccountRepository = userAccountRepository;
    this.passwordCredentialService = passwordCredentialService;
    this.objectMapper = objectMapper;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request,
      HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication != null
        && authentication.isAuthenticated()
        && authentication.getPrincipal() instanceof AppUserDetails principal) {
      String path = request.getServletPath();
      if (!isAllowedWhileMustChange(path)) {
        Long userId = principal.getUser().getId();
        UserAccount user = userAccountRepository.findById(userId).orElse(null);
        if (user != null && passwordCredentialService.requiresPasswordChange(user)) {
          response.setStatus(HttpServletResponse.SC_FORBIDDEN);
          response.setContentType(MediaType.APPLICATION_JSON_VALUE);
          objectMapper.writeValue(
              response.getOutputStream(),
              Map.of("message", MSG_MUST_CHANGE, "mustChangePassword", true));
          return;
        }
      }
    }
    filterChain.doFilter(request, response);
  }

  /** Public branding and license stay readable on login / ganti-password screens. */
  private static boolean isAllowedWhileMustChange(String path) {
    if (ALLOWED_PATHS.contains(path)) {
      return true;
    }
    return path != null
        && (path.startsWith("/api/public/branding")
            || path.startsWith("/api/public/license")
            || path.startsWith("/api/public/version"));
  }
}
