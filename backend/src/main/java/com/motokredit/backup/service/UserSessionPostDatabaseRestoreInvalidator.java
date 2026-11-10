package com.motokredit.backup.service;

import com.motokredit.auth.session.UserSessionTracker;
import org.springframework.stereotype.Component;

/** Implementasi default: invalidate seluruh sesi lewat {@link UserSessionTracker}. */
@Component
class UserSessionPostDatabaseRestoreInvalidator implements PostDatabaseRestoreSessionInvalidator {

  private final UserSessionTracker userSessionTracker;

  UserSessionPostDatabaseRestoreInvalidator(UserSessionTracker userSessionTracker) {
    this.userSessionTracker = userSessionTracker;
  }

  @Override
  public void invalidateAllSessions() {
    userSessionTracker.invalidateAll();
  }
}
