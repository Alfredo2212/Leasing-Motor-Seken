package com.xentrix.edge.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xentrix.edge.security.EdgeApiKeyFilter;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties({EdgeApiKeyProperties.class, EdgeBapProperties.class})
public class EdgeSecurityConfig {

  @Bean
  SecurityFilterChain securityFilterChain(
      HttpSecurity http, EdgeApiKeyProperties apiKeyProperties, ObjectMapper objectMapper)
      throws Exception {
    EdgeApiKeyFilter apiKeyFilter = new EdgeApiKeyFilter(apiKeyProperties, objectMapper);

    http.csrf(csrf -> csrf.disable())
        .cors(Customizer.withDefaults())
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
        .authorizeHttpRequests(
            auth ->
                auth.requestMatchers("/api/health", "/actuator/health")
                    .permitAll()
                    .requestMatchers("/api/core/**")
                    .permitAll() // diautentikasi oleh EdgeApiKeyFilter
                    .requestMatchers("/api/auth/**")
                    .permitAll()
                    // Face / Absensi cek HttpSession di service (login cookie permanen)
                    .requestMatchers(
                        "/api/face/**",
                        "/api/absensi/**",
                        "/api/bap/**",
                        "/api/collector/**",
                        "/api/otorisasi/**")
                    .permitAll()
                    .anyRequest()
                    .authenticated())
        .exceptionHandling(
            ex ->
                ex.authenticationEntryPoint(
                    (request, response, authException) -> {
                      response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                      response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                      objectMapper.writeValue(
                          response.getOutputStream(),
                          Map.of("message", "Belum login atau sesi berakhir."));
                    }))
        .addFilterBefore(apiKeyFilter, UsernamePasswordAuthenticationFilter.class);

    return http.build();
  }
}
