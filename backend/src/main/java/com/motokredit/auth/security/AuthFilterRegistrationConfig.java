package com.motokredit.auth.security;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Keep auth filters only in SecurityFilterChain (avoid double servlet registration).
 */
@Configuration
public class AuthFilterRegistrationConfig {

  @Bean
  public FilterRegistrationBean<UserSessionBindFilter> userSessionBindFilterRegistration(
      UserSessionBindFilter filter) {
    FilterRegistrationBean<UserSessionBindFilter> registration = new FilterRegistrationBean<>(filter);
    registration.setEnabled(false);
    return registration;
  }

  @Bean
  public FilterRegistrationBean<LockedAccountFilter> lockedAccountFilterRegistration(
      LockedAccountFilter filter) {
    FilterRegistrationBean<LockedAccountFilter> registration = new FilterRegistrationBean<>(filter);
    registration.setEnabled(false);
    return registration;
  }

  @Bean
  public FilterRegistrationBean<LicenseLockFilter> licenseLockFilterRegistration(
      LicenseLockFilter filter) {
    FilterRegistrationBean<LicenseLockFilter> registration = new FilterRegistrationBean<>(filter);
    registration.setEnabled(false);
    return registration;
  }

  @Bean
  public FilterRegistrationBean<MustChangePasswordFilter> mustChangePasswordFilterRegistration(
      MustChangePasswordFilter filter) {
    FilterRegistrationBean<MustChangePasswordFilter> registration =
        new FilterRegistrationBean<>(filter);
    registration.setEnabled(false);
    return registration;
  }
}
