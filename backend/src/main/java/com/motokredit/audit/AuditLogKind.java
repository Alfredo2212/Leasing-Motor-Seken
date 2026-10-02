package com.motokredit.audit;

import com.motokredit.access.MenuCodes;
import com.motokredit.common.web.ApiException;
import java.util.Locale;
import org.springframework.http.HttpStatus;

/** Jenis file audit harian di bawah FILE_STORAGE_PATH_AUDIT. */
public enum AuditLogKind {
  INTERFACE("interface", MenuCodes.AUDIT_LOG_INTERFACE),
  DATABASE("database", MenuCodes.AUDIT_LOG_DATABASE),
  BACKEND("backend", MenuCodes.AUDIT_LOG_BACKEND);

  private final String folder;
  private final String menuCode;

  AuditLogKind(String folder, String menuCode) {
    this.folder = folder;
    this.menuCode = menuCode;
  }

  public String folder() {
    return folder;
  }

  public String menuCode() {
    return menuCode;
  }

  public static AuditLogKind fromParam(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Parameter kind wajib diisi.");
    }
    String normalized = raw.trim().toLowerCase(Locale.ROOT);
    for (AuditLogKind kind : values()) {
      if (kind.folder.equals(normalized) || kind.name().equalsIgnoreCase(raw.trim())) {
        return kind;
      }
    }
    throw new ApiException(
        HttpStatus.BAD_REQUEST, "Parameter kind tidak valid. Gunakan: interface, database, backend.");
  }
}
