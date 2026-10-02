package com.motokredit.auth.security;

import com.motokredit.auth.domain.SecuritySetting;
import com.motokredit.auth.repo.SecuritySettingRepository;
import com.motokredit.common.web.ApiException;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Global security settings (key/value). Session idle is applied to HttpSession.maxInactiveInterval.
 *
 * <p>Behavior for existing sessions: value is re-applied on each authenticated request
 * (see {@link UserSessionBindFilter}), so a settings change takes effect on the next activity
 * for that session. New logins also get the current value immediately.
 */
@Service
public class SecuritySettingService {

  public static final int DEFAULT_SESSION_IDLE_MINUTES = 15;
  private static final long CACHE_TTL_MS = 5_000L;

  private final SecuritySettingRepository securitySettingRepository;

  private volatile int cachedMinutes = DEFAULT_SESSION_IDLE_MINUTES;
  private volatile long cachedAtMs = 0L;

  public SecuritySettingService(SecuritySettingRepository securitySettingRepository) {
    this.securitySettingRepository = securitySettingRepository;
  }

  public int getSessionIdleMinutes() {
    long now = System.currentTimeMillis();
    if (now - cachedAtMs < CACHE_TTL_MS && cachedAtMs > 0L) {
      return cachedMinutes;
    }
    int minutes = securitySettingRepository
        .findById(SecuritySetting.SESSION_IDLE_MINUTES)
        .map(SecuritySetting::getSettingValue)
        .map(this::parsePositiveMinutes)
        .orElse(DEFAULT_SESSION_IDLE_MINUTES);
    cachedMinutes = minutes;
    cachedAtMs = now;
    return minutes;
  }

  @Transactional
  public int updateSessionIdleMinutes(int minutes) {
    if (minutes <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Waktu Session Autokick harus lebih dari 0 menit");
    }
    SecuritySetting row = securitySettingRepository
        .findById(SecuritySetting.SESSION_IDLE_MINUTES)
        .orElseGet(() -> {
          SecuritySetting created = new SecuritySetting();
          created.setSettingKey(SecuritySetting.SESSION_IDLE_MINUTES);
          return created;
        });
    row.setSettingValue(String.valueOf(minutes));
    row.touchUpdatedAt();
    securitySettingRepository.save(row);
    cachedMinutes = minutes;
    cachedAtMs = System.currentTimeMillis();
    return minutes;
  }

  /**
   * Apply current idle setting to the session (seconds). Safe no-op if session is null/invalid.
   */
  public void applyToSession(HttpSession session) {
    if (session == null) {
      return;
    }
    try {
      int minutes = getSessionIdleMinutes();
      session.setMaxInactiveInterval(minutes * 60);
    } catch (IllegalStateException ignored) {
      // session already invalidated
    }
  }

  private int parsePositiveMinutes(String raw) {
    try {
      int value = Integer.parseInt(raw.trim());
      return value > 0 ? value : DEFAULT_SESSION_IDLE_MINUTES;
    } catch (NumberFormatException ex) {
      return DEFAULT_SESSION_IDLE_MINUTES;
    }
  }
}
