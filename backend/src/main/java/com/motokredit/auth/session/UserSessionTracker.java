package com.motokredit.auth.session;

import jakarta.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * In-memory multi-session registry (no Spring Session in this project).
 * Binds HttpSession objects per userId so lockout can invalidate all concurrent sessions.
 * Single-node only — restart clears the map (sessions die with the JVM anyway).
 */
@Component
public class UserSessionTracker {

  private static final Logger log = LoggerFactory.getLogger(UserSessionTracker.class);

  private final Map<Long, Set<HttpSession>> sessionsByUserId = new ConcurrentHashMap<>();
  private final Map<String, Long> userIdBySessionId = new ConcurrentHashMap<>();

  public void bind(Long userId, HttpSession session) {
    if (userId == null || session == null) {
      return;
    }
    String sessionId = session.getId();
    Long previousUserId = userIdBySessionId.put(sessionId, userId);
    if (previousUserId != null && !previousUserId.equals(userId)) {
      Set<HttpSession> previous = sessionsByUserId.get(previousUserId);
      if (previous != null) {
        previous.remove(session);
      }
    }
    sessionsByUserId
        .computeIfAbsent(userId, id -> ConcurrentHashMap.newKeySet())
        .add(session);
  }

  public void unbind(HttpSession session) {
    if (session == null) {
      return;
    }
    Long userId = userIdBySessionId.remove(session.getId());
    if (userId == null) {
      return;
    }
    Set<HttpSession> sessions = sessionsByUserId.get(userId);
    if (sessions != null) {
      sessions.remove(session);
      if (sessions.isEmpty()) {
        sessionsByUserId.remove(userId, sessions);
      }
    }
  }

  /**
   * Invalidate every tracked HttpSession for the user. Safe to call from lock package.
   */
  public void invalidateAllForUser(Long userId) {
    if (userId == null) {
      return;
    }
    Set<HttpSession> sessions = sessionsByUserId.remove(userId);
    if (sessions == null || sessions.isEmpty()) {
      return;
    }
    List<HttpSession> snapshot = new ArrayList<>(sessions);
    for (HttpSession session : snapshot) {
      try {
        userIdBySessionId.remove(session.getId());
        session.invalidate();
      } catch (IllegalStateException alreadyInvalid) {
        // session already dead
      } catch (Exception ex) {
        log.warn("Gagal invalidate session untuk userId={}: {}", userId, ex.toString());
      }
    }
  }

  /**
   * Invalidate every tracked session (semua user). Dipakai setelah restore database penuh agar
   * semua klien wajib login ulang.
   */
  public void invalidateAll() {
    List<Long> userIds = new ArrayList<>(sessionsByUserId.keySet());
    for (Long userId : userIds) {
      invalidateAllForUser(userId);
    }
  }
}
