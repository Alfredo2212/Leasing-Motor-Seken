package com.xentrix.edge.web;

import com.xentrix.edge.service.EdgeDenahPushService;
import com.xentrix.edge.web.dto.EdgeDenahPushRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Terima push titik Denah dari CORE (API key). Tidak menyimpan PNG Google. */
@RestController
@RequestMapping("/api/core/denah")
public class CoreDenahPushController {

  private final EdgeDenahPushService pushService;

  public CoreDenahPushController(EdgeDenahPushService pushService) {
    this.pushService = pushService;
  }

  @PostMapping("/push")
  public ResponseEntity<Map<String, Object>> push(@RequestBody EdgeDenahPushRequest request) {
    int upserted = pushService.upsertAll(request);
    return ResponseEntity.ok(
        Map.of(
            "ok",
            true,
            "upserted",
            upserted,
            "message",
            "Push denah diterima (" + upserted + " titik)."));
  }
}
