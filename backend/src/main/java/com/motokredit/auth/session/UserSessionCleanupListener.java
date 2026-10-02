package com.motokredit.auth.session;

import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;
import org.springframework.stereotype.Component;

@Component
public class UserSessionCleanupListener implements HttpSessionListener {

  private final UserSessionTracker userSessionTracker;

  public UserSessionCleanupListener(UserSessionTracker userSessionTracker) {
    this.userSessionTracker = userSessionTracker;
  }

  @Override
  public void sessionDestroyed(HttpSessionEvent se) {
    userSessionTracker.unbind(se.getSession());
  }
}
