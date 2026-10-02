package com.motokredit.auth.audit;

/**
 * Security audit event type constants (DB-only for now).
 */
public final class SecurityAuditEventTypes {

  public static final String LOGIN_SUCCESS = "LOGIN_SUCCESS";
  public static final String LOGIN_FAIL = "LOGIN_FAIL";
  public static final String LOCK = "LOCK";
  public static final String UNLOCK = "UNLOCK";
  public static final String RESET_PASSWORD = "RESET_PASSWORD";
  public static final String CHANGE_PASSWORD = "CHANGE_PASSWORD";
  public static final String USER_CREATED_TEMP_PASSWORD = "USER_CREATED_TEMP_PASSWORD";

  private SecurityAuditEventTypes() {
  }
}
