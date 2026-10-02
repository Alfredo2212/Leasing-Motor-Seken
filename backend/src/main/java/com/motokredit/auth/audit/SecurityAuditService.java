package com.motokredit.auth.audit;

import com.motokredit.auth.domain.SecurityAuditEvent;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.SecurityAuditEventRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
public class SecurityAuditService {

  private final SecurityAuditEventRepository repository;

  public SecurityAuditService(SecurityAuditEventRepository repository) {
    this.repository = repository;
  }

  @Transactional
  public void record(
      String eventType,
      UserAccount subject,
      UserAccount actor,
      String detail) {
    SecurityAuditEvent event = new SecurityAuditEvent();
    event.setEventType(eventType);
    if (subject != null) {
      event.setUserId(subject.getId());
      event.setUsername(subject.getUsername());
    }
    if (actor != null) {
      event.setActorUserId(actor.getId());
      event.setActorUsername(actor.getUsername());
    }
    event.setIpAddress(resolveClientIp());
    event.setDetail(blankToNull(detail));
    repository.save(event);
  }

  @Transactional
  public void recordLoginFail(String attemptedUsername, String detail) {
    SecurityAuditEvent event = new SecurityAuditEvent();
    event.setEventType(SecurityAuditEventTypes.LOGIN_FAIL);
    event.setUsername(blankToNull(attemptedUsername));
    event.setIpAddress(resolveClientIp());
    event.setDetail(blankToNull(detail));
    repository.save(event);
  }

  /** IP klien dari X-Forwarded-For (hop pertama) atau remoteAddr; null jika tidak ada request. */
  public static String resolveClientIp() {
    try {
      ServletRequestAttributes attrs =
          (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
      if (attrs == null) {
        return null;
      }
      HttpServletRequest request = attrs.getRequest();
      String forwarded = request.getHeader("X-Forwarded-For");
      if (forwarded != null && !forwarded.isBlank()) {
        return forwarded.split(",")[0].trim();
      }
      return request.getRemoteAddr();
    } catch (Exception ignored) {
      return null;
    }
  }

  private static String blankToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }
}
