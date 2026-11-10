package com.motokredit.auth.audit;

/**
 * Security audit event type constants (DB-only for now).
 */
public final class SecurityAuditEventTypes {

  public static final String LOGIN_SUCCESS = "LOGIN_SUCCESS";
  public static final String LOGIN_FAIL = "LOGIN_FAIL";
  /** Wrong password during otorisasi / MEJA verify (shared fail-counter). */
  public static final String PASSWORD_VERIFY_FAIL = "PASSWORD_VERIFY_FAIL";
  public static final String LOCK = "LOCK";
  public static final String UNLOCK = "UNLOCK";
  public static final String RESET_PASSWORD = "RESET_PASSWORD";
  public static final String CHANGE_PASSWORD = "CHANGE_PASSWORD";
  public static final String USER_CREATED_TEMP_PASSWORD = "USER_CREATED_TEMP_PASSWORD";

  public static final String BACKUP_DATABASE = "BACKUP_DATABASE";
  public static final String RESTORE_DATABASE = "RESTORE_DATABASE";
  public static final String BACKUP_UPLOADS = "BACKUP_UPLOADS";
  public static final String RESTORE_UPLOADS = "RESTORE_UPLOADS";
  public static final String BACKUP_AUTO_DOWNLOAD = "BACKUP_AUTO_DOWNLOAD";

  private SecurityAuditEventTypes() {
  }
}
