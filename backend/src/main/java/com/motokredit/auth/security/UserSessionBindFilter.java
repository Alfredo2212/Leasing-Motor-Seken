package com.motokredit.auth.security;

import com.motokredit.auth.session.UserSessionTracker;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Keeps UserSessionTracker in sync for authenticated requests (multi-session support).
 * Also re-applies session_idle_minutes so setting changes take effect on next activity.
 */
@Component
public class UserSessionBindFilter extends OncePerRequestFilter {

  private final UserSessionTracker userSessionTracker;
  private final SecuritySettingService securitySettingService;

  public UserSessionBindFilter(
      UserSessionTracker userSessionTracker,
      SecuritySettingService securitySettingService) {
    this.userSessionTracker = userSessionTracker;
    this.securitySettingService = securitySettingService;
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
      HttpSession session = request.getSession(false);
      if (session != null) {
        securitySettingService.applyToSession(session);
        userSessionTracker.bind(principal.getUser().getId(), session);
      }
    }
    filterChain.doFilter(request, response);
  }
}
