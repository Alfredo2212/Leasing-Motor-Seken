package com.xentrix.hq.web;

import com.xentrix.hq.service.HqAuthService;
import com.xentrix.hq.web.dto.HqLoginRequest;
import com.xentrix.hq.web.dto.HqSessionResponse;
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

  private final HqAuthService authService;

  public AuthController(HqAuthService authService) {
    this.authService = authService;
  }

  @GetMapping("/session")
  public ResponseEntity<HqSessionResponse> session(HttpServletRequest request) {
    return ResponseEntity.ok(authService.currentSession(request));
  }

  @PostMapping("/login")
  public ResponseEntity<HqSessionResponse> login(
      @RequestBody HqLoginRequest body, HttpServletRequest request) {
    return ResponseEntity.ok(authService.login(body, request));
  }

  @PostMapping("/logout")
  public ResponseEntity<Map<String, String>> logout(HttpServletRequest request) {
    authService.logout(request);
    return ResponseEntity.ok(Map.of("message", "Sesi HQ diakhiri."));
  }
}
