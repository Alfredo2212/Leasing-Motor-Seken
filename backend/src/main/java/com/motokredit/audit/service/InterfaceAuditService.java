package com.motokredit.audit.service;

import com.motokredit.audit.AuditLogKind;
import com.motokredit.audit.web.dto.InterfaceAuditRequest;
import com.motokredit.auth.audit.SecurityAuditService;
import com.motokredit.auth.security.AppUserDetails;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

/**
 * Menulis satu baris audit interface (aksi UI bermakna) ke file harian.
 *
 * <p>Format: {@code ts | user=... | ip=... | action=... | page=... | detail=...}
 */
@Service
public class InterfaceAuditService {

  private static final DateTimeFormatter TS =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

  /** Key sensitif diikuti =/: lalu nilai → diganti ***. */
  private static final Pattern SENSITIVE_KV =
      Pattern.compile(
          "(?i)(password|passwd|pwd|token|secret|authorization|auth|refresh[_-]?token|"
              + "access[_-]?token|api[_-]?key|bearer|hash)\\s*([:=]\\s*)([^\\s|&,;\"']+)");

  private static final Pattern SENSITIVE_JSON =
      Pattern.compile(
          "(?i)(\"(?:password|passwd|pwd|token|secret|authorization|refreshToken|"
              + "accessToken|apiKey|oldPassword|newPassword)\"\\s*:\\s*\")([^\"]*)(\")");

  private static final Pattern BEARER =
      Pattern.compile("(?i)\\bBearer\\s+[A-Za-z0-9\\-._~+/]+=*");

  private final AuditLogFileService auditLogFileService;

  public InterfaceAuditService(AuditLogFileService auditLogFileService) {
    this.auditLogFileService = auditLogFileService;
  }

  public void record(AppUserDetails principal, InterfaceAuditRequest request) {
    String username =
        principal != null && principal.getUsername() != null && !principal.getUsername().isBlank()
            ? compact(principal.getUsername(), 64)
            : "anonymous";
    String ip = SecurityAuditService.resolveClientIp();
    if (ip == null || ip.isBlank()) {
      ip = "-";
    } else {
      ip = compact(ip, 64);
    }

    String action = compact(request.action(), 64);
    String page = compact(request.page(), 256);
    String detail = maskSensitive(compact(request.detail() == null ? "" : request.detail(), 500));
    if (detail.isEmpty()) {
      detail = "-";
    }

    String line =
        LocalDateTime.now().format(TS)
            + " | user="
            + username
            + " | ip="
            + ip
            + " | action="
            + action
            + " | page="
            + page
            + " | detail="
            + detail;

    auditLogFileService.appendLine(AuditLogKind.INTERFACE, line);
  }

  /** Best-effort masking untuk detail UI / baris log backend. */
  public static String maskSensitive(String value) {
    if (value == null || value.isEmpty()) {
      return value == null ? "" : value;
    }
    String out = SENSITIVE_KV.matcher(value).replaceAll("$1$2***");
    out = SENSITIVE_JSON.matcher(out).replaceAll("$1***$3");
    out = BEARER.matcher(out).replaceAll("Bearer ***");
    return out;
  }

  private static String compact(String raw, int max) {
    if (raw == null) {
      return "";
    }
    String s = raw.replace('\n', ' ').replace('\r', ' ').trim();
    // Hindari memecah format pipe-delimited
    s = s.replace('|', '/');
    if (s.length() > max) {
      return s.substring(0, max);
    }
    return s;
  }
}
