package com.xentrix.edge.web;

import com.xentrix.edge.service.EdgeAuthService;
import com.xentrix.edge.web.dto.EdgeLoginRequest;
import com.xentrix.edge.web.dto.EdgeSessionResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

  private final EdgeAuthService authService;

  public AuthController(EdgeAuthService authService) {
    this.authService = authService;
  }

  @GetMapping("/session")
  public ResponseEntity<EdgeSessionResponse> session(HttpServletRequest request) {
    return ResponseEntity.ok(authService.currentSession(request));
  }

  @PostMapping("/login")
  public ResponseEntity<EdgeSessionResponse> login(
      @RequestBody EdgeLoginRequest body, HttpServletRequest request) {
    return ResponseEntity.ok(authService.login(body, request));
  }

  @PostMapping("/logout")
  public ResponseEntity<Map<String, String>> logout(HttpServletRequest request) {
    authService.logout(request);
    return ResponseEntity.ok(Map.of("message", "Sesi Edge diakhiri."));
  }
}
