package com.motokredit.auth.password;

import com.motokredit.common.web.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Light in-memory IP throttle for POST /api/auth/login.
 * Default: max 20 attempts per IP within a 60-second sliding window.
 */
@Component
public class LoginIpThrottle {

  private static final int MAX_ATTEMPTS = 20;
  private static final long WINDOW_MILLIS = 60_000L;

  private final Map<String, Deque<Long>> attemptsByIp = new ConcurrentHashMap<>();

  public void checkOrThrow(HttpServletRequest request) {
    String ip = resolveClientIp(request);
    long now = Instant.now().toEpochMilli();
    Deque<Long> timestamps = attemptsByIp.computeIfAbsent(ip, key -> new ArrayDeque<>());
    synchronized (timestamps) {
      prune(timestamps, now);
      if (timestamps.size() >= MAX_ATTEMPTS) {
        throw new ApiException(
            HttpStatus.TOO_MANY_REQUESTS,
            "Terlalu banyak percobaan login. Coba lagi dalam beberapa saat.");
      }
      timestamps.addLast(now);
    }
  }

  private static void prune(Deque<Long> timestamps, long now) {
    long cutoff = now - WINDOW_MILLIS;
    Iterator<Long> it = timestamps.iterator();
    while (it.hasNext()) {
      Long ts = it.next();
      if (ts == null || ts < cutoff) {
        it.remove();
      } else {
        break;
      }
    }
  }

  private static String resolveClientIp(HttpServletRequest request) {
    String forwarded = request.getHeader("X-Forwarded-For");
    if (forwarded != null && !forwarded.isBlank()) {
      return forwarded.split(",")[0].trim();
    }
    String remote = request.getRemoteAddr();
    return remote == null || remote.isBlank() ? "unknown" : remote;
  }
}
