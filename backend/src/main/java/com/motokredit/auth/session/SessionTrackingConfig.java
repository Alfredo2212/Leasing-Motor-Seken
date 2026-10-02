package com.motokredit.auth.session;

import org.springframework.boot.web.servlet.ServletListenerRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SessionTrackingConfig {

  @Bean
  public ServletListenerRegistrationBean<UserSessionCleanupListener> userSessionCleanupListenerRegistration(
      UserSessionCleanupListener listener) {
    return new ServletListenerRegistrationBean<>(listener);
  }
}
