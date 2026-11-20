package com.xentrix.edge.web;

import com.xentrix.edge.service.EdgeKehadiranPushService;
import com.xentrix.edge.web.dto.EdgeKehadiranPushRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Terima push titik Kehadiran dari CORE (API key). */
@RestController
@RequestMapping("/api/core/kehadiran")
public class CoreKehadiranPushController {

  private final EdgeKehadiranPushService pushService;

  public CoreKehadiranPushController(EdgeKehadiranPushService pushService) {
    this.pushService = pushService;
  }

  @PostMapping("/push")
  public ResponseEntity<Map<String, Object>> push(@RequestBody EdgeKehadiranPushRequest request) {
    int upserted = pushService.upsertAll(request);
    return ResponseEntity.ok(
        Map.of(
            "ok",
            true,
            "upserted",
            upserted,
            "message",
            "Push kehadiran diterima (" + upserted + " titik)."));
  }
}
