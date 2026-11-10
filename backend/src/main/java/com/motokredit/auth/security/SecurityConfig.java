package com.motokredit.auth.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.context.SecurityContextRepository;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

  private final ObjectMapper objectMapper;
  private final UserSessionBindFilter userSessionBindFilter;
  private final LockedAccountFilter lockedAccountFilter;
  private final LicenseLockFilter licenseLockFilter;
  private final MustChangePasswordFilter mustChangePasswordFilter;

  public SecurityConfig(
      ObjectMapper objectMapper,
      UserSessionBindFilter userSessionBindFilter,
      LockedAccountFilter lockedAccountFilter,
      LicenseLockFilter licenseLockFilter,
      MustChangePasswordFilter mustChangePasswordFilter) {
    this.objectMapper = objectMapper;
    this.userSessionBindFilter = userSessionBindFilter;
    this.lockedAccountFilter = lockedAccountFilter;
    this.licenseLockFilter = licenseLockFilter;
    this.mustChangePasswordFilter = mustChangePasswordFilter;
  }

  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    http
        .csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
        .securityContext(context -> context.securityContextRepository(securityContextRepository()))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers(
                "/actuator/health",
                "/api/auth/login",
                "/api/auth/logout",
                "/api/public/branding",
                "/api/public/branding/**",
                "/api/public/license",
                "/api/public/license/**",
                "/api/public/version",
                "/api/public/version/**")
            .permitAll()
            .anyRequest().authenticated())
        .exceptionHandling(ex -> ex
            .authenticationEntryPoint((request, response, authException) -> {
              response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
              response.setContentType(MediaType.APPLICATION_JSON_VALUE);
              objectMapper.writeValue(response.getOutputStream(),
                  Map.of("message", "Belum login atau sesi berakhir"));
            })
            .accessDeniedHandler((request, response, accessDeniedException) -> {
              response.setStatus(HttpServletResponse.SC_FORBIDDEN);
              response.setContentType(MediaType.APPLICATION_JSON_VALUE);
              objectMapper.writeValue(response.getOutputStream(),
                  Map.of("message", "Akses ditolak"));
            }))
        .formLogin(AbstractHttpConfigurer::disable)
        .httpBasic(AbstractHttpConfigurer::disable)
        .logout(AbstractHttpConfigurer::disable)
        .addFilterAfter(userSessionBindFilter, SecurityContextHolderFilter.class)
        .addFilterAfter(lockedAccountFilter, UserSessionBindFilter.class)
        .addFilterAfter(licenseLockFilter, LockedAccountFilter.class)
        .addFilterAfter(mustChangePasswordFilter, LicenseLockFilter.class);

    return http.build();
  }

  @Bean
  public SecurityContextRepository securityContextRepository() {
    return new HttpSessionSecurityContextRepository();
  }

  @Bean
  public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration)
      throws Exception {
    return configuration.getAuthenticationManager();
  }
}
