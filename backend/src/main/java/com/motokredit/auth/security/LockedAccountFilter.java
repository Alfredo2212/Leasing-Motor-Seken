package com.motokredit.auth.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.auth.domain.AccountStatus;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.PasswordAuthGuard;
import com.motokredit.auth.repo.UserAccountRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Fail-closed: if an authenticated session belongs to a LOCKED account, kick it.
 */
@Component
public class LockedAccountFilter extends OncePerRequestFilter {

  private final UserAccountRepository userAccountRepository;
  private final ObjectMapper objectMapper;

  public LockedAccountFilter(
      UserAccountRepository userAccountRepository,
      ObjectMapper objectMapper) {
    this.userAccountRepository = userAccountRepository;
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
      Long userId = principal.getUser().getId();
      AccountStatus status = userAccountRepository.findById(userId)
          .map(UserAccount::getAccountStatus)
          .orElse(AccountStatus.LOCKED);
      if (status == AccountStatus.LOCKED) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
          try {
            session.invalidate();
          } catch (IllegalStateException ignored) {
            // already invalid
          }
        }
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(
            response.getOutputStream(),
            Map.of("message", PasswordAuthGuard.MSG_ACCOUNT_LOCKED));
        return;
      }
    }
    filterChain.doFilter(request, response);
  }
}
