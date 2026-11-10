package com.motokredit.auth.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.license.service.LicenseService;
import com.motokredit.license.web.dto.LicenseLockedResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Locale;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Fail-closed: sesi yang sudah login ditendang saat lisensi LOCKED.
 * Health, logout, branding publik, dan lisensi publik tetap lewat.
 */
@Component
public class LicenseLockFilter extends OncePerRequestFilter {

  private final LicenseService licenseService;
  private final ObjectMapper objectMapper;

  public LicenseLockFilter(LicenseService licenseService, ObjectMapper objectMapper) {
    this.licenseService = licenseService;
    this.objectMapper = objectMapper;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request,
      HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {
    if (isAllowedWhileLocked(requestPath(request)) || !isAppUser()) {
      filterChain.doFilter(request, response);
      return;
    }
    if (licenseService.status().loginBlocked()) {
      SecurityContextHolder.clearContext();
      HttpSession session = request.getSession(false);
      if (session != null) {
        try {
          session.invalidate();
        } catch (IllegalStateException ignored) {
          // already invalid
        }
      }
      response.setStatus(HttpServletResponse.SC_FORBIDDEN);
      response.setContentType(MediaType.APPLICATION_JSON_VALUE);
      objectMapper.writeValue(response.getOutputStream(), LicenseLockedResponse.of());
      return;
    }
    filterChain.doFilter(request, response);
  }

  private static boolean isAppUser() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    return authentication != null
        && authentication.isAuthenticated()
        && authentication.getPrincipal() instanceof AppUserDetails;
  }

  static boolean isAllowedWhileLocked(String path) {
    if (path == null || path.isEmpty() || hasParentSegment(path)) {
      return false;
    }
    return "/actuator/health".equals(path)
        || "/api/auth/logout".equals(path)
        || "/api/public/branding".equals(path)
        || path.startsWith("/api/public/branding/")
        || "/api/public/license".equals(path)
        || path.startsWith("/api/public/license/")
        || "/api/public/version".equals(path)
        || path.startsWith("/api/public/version/");
  }

  /** Tolak segmen {@code ..} mentah maupun tersandi, supaya allow-list tidak dipakai meloncat path. */
  static boolean hasParentSegment(String path) {
    String lower = path.toLowerCase(Locale.ROOT);
    return lower.contains("..")
        || lower.contains("%2e%2e")
        || lower.contains("%2e.")
        || lower.contains(".%2e");
  }

  static String requestPath(HttpServletRequest request) {
    String uri = request.getRequestURI();
    if (uri == null) {
      return "";
    }
    String context = request.getContextPath();
    if (context != null && !context.isEmpty() && uri.startsWith(context)) {
      return uri.substring(context.length());
    }
    return uri;
  }
}
