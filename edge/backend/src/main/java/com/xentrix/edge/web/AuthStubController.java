package com.xentrix.edge.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Stub auth session cookie Edge (nama cookie {@code XENTRIX_EDGE_SESSION} — terpisah dari CORE).
 * Login penuh + face-api menyusul phase berikutnya.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthStubController {

  @GetMapping("/session")
  public ResponseEntity<Map<String, Object>> session(HttpServletRequest request) {
    HttpSession session = request.getSession(false);
    boolean active = session != null && Boolean.TRUE.equals(session.getAttribute("edgeShell"));
    return ResponseEntity.ok(
        Map.of(
            "authenticated",
            active,
            "product",
            "Xentrix EDGE",
            "message",
            active ? "Sesi Edge aktif." : "Belum login ke Edge."));
  }

  @PostMapping("/shell-login")
  public ResponseEntity<Map<String, Object>> shellLogin(HttpServletRequest request) {
    HttpSession session = request.getSession(true);
    session.setAttribute("edgeShell", true);
    return ResponseEntity.ok(
        Map.of(
            "authenticated", true,
            "message", "Sesi shell Edge dibuat (stub — ganti login penuh nanti)."));
  }

  @PostMapping("/logout")
  public ResponseEntity<Map<String, Object>> logout(HttpServletRequest request) {
    HttpSession session = request.getSession(false);
    if (session != null) {
      session.invalidate();
    }
    return ResponseEntity.ok(Map.of("message", "Sesi Edge diakhiri."));
  }
}
