package com.xentrix.edge.web;

import com.xentrix.edge.service.EdgeUserPushService;
import com.xentrix.edge.web.dto.EdgeUserPushRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Terima push user dari CORE (API key). */
@RestController
@RequestMapping("/api/core/users")
public class CoreUserPushController {

  private final EdgeUserPushService pushService;

  public CoreUserPushController(EdgeUserPushService pushService) {
    this.pushService = pushService;
  }

  @PostMapping("/push")
  public ResponseEntity<Map<String, Object>> push(@RequestBody EdgeUserPushRequest request) {
    int upserted = pushService.upsertAll(request);
    return ResponseEntity.ok(
        Map.of(
            "ok",
            true,
            "upserted",
            upserted,
            "message",
            "Push user diterima (" + upserted + " user)."));
  }
}
