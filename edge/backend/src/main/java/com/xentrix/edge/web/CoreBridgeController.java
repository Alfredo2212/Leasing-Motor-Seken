package com.xentrix.edge.web;

import java.time.Instant;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoint pull/push CORE — dilindungi {@code X-Edge-Api-Key}. */
@RestController
@RequestMapping("/api/core")
public class CoreBridgeController {

  @GetMapping("/health")
  public ResponseEntity<Map<String, Object>> health() {
    return ResponseEntity.ok(
        Map.of(
            "status", "UP",
            "product", "Xentrix EDGE",
            "bridge", "core",
            "ts", Instant.now().toString()));
  }

  @PostMapping("/ping")
  public ResponseEntity<Map<String, Object>> ping() {
    return ResponseEntity.ok(
        Map.of(
            "ok", true,
            "message", "Bridge CORE↔Edge siap.",
            "ts", Instant.now().toString()));
  }
}
