package com.xentrix.edge.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xentrix.edge.config.EdgeApiKeyProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Autentikasi bridge CORE↔Edge via header {@code X-Edge-Api-Key} untuk path {@code /api/core/**}.
 */
public class EdgeApiKeyFilter extends OncePerRequestFilter {

  public static final String HEADER = "X-Edge-Api-Key";

  private final EdgeApiKeyProperties properties;
  private final ObjectMapper objectMapper;

  public EdgeApiKeyFilter(EdgeApiKeyProperties properties, ObjectMapper objectMapper) {
    this.properties = properties;
    this.objectMapper = objectMapper;
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    String path = request.getRequestURI();
    return path == null || !path.startsWith("/api/core/");
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String provided = request.getHeader(HEADER);
    String expected = properties.getApiKey();
    if (provided == null
        || expected == null
        || expected.isBlank()
        || !constantTimeEquals(provided.trim(), expected.trim())) {
      response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
      response.setContentType(MediaType.APPLICATION_JSON_VALUE);
      objectMapper.writeValue(
          response.getOutputStream(), Map.of("message", "API key Edge tidak valid."));
      return;
    }
    var auth =
        new UsernamePasswordAuthenticationToken(
            "core-bridge", null, AuthorityUtils.createAuthorityList("ROLE_CORE_BRIDGE"));
    SecurityContextHolder.getContext().setAuthentication(auth);
    filterChain.doFilter(request, response);
  }

  private static boolean constantTimeEquals(String a, String b) {
    byte[] left = a.getBytes(StandardCharsets.UTF_8);
    byte[] right = b.getBytes(StandardCharsets.UTF_8);
    if (left.length != right.length) {
      return false;
    }
    return MessageDigest.isEqual(left, right);
  }
}
