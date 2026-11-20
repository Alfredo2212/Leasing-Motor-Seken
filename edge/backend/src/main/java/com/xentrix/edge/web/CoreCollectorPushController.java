package com.xentrix.edge.web;

import com.xentrix.edge.service.EdgeCollectorAngsuranPushService;
import com.xentrix.edge.service.EdgeCollectorFeedbackExportService;
import com.xentrix.edge.service.EdgeCollectorPantauPushService;
import com.xentrix.edge.service.EdgeCollectorPoolPushService;
import com.xentrix.edge.web.dto.EdgeCollectorAngsuranPushRequest;
import com.xentrix.edge.web.dto.EdgeCollectorFeedbackAckRequest;
import com.xentrix.edge.web.dto.EdgeCollectorFeedbackExportResponse;
import com.xentrix.edge.web.dto.EdgeCollectorPantauPushRequest;
import com.xentrix.edge.web.dto.EdgeCollectorPoolPushRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/core/collector")
public class CoreCollectorPushController {

  private final EdgeCollectorPoolPushService poolPushService;
  private final EdgeCollectorAngsuranPushService angsuranPushService;
  private final EdgeCollectorPantauPushService pantauPushService;
  private final EdgeCollectorFeedbackExportService feedbackExportService;

  public CoreCollectorPushController(
      EdgeCollectorPoolPushService poolPushService,
      EdgeCollectorAngsuranPushService angsuranPushService,
      EdgeCollectorPantauPushService pantauPushService,
      EdgeCollectorFeedbackExportService feedbackExportService) {
    this.poolPushService = poolPushService;
    this.angsuranPushService = angsuranPushService;
    this.pantauPushService = pantauPushService;
    this.feedbackExportService = feedbackExportService;
  }

  @PostMapping("/pool/push")
  public ResponseEntity<Map<String, Object>> pushPool(@RequestBody EdgeCollectorPoolPushRequest request) {
    int upserted = poolPushService.upsertAll(request);
    return ResponseEntity.ok(
        Map.of("ok", true, "upserted", upserted, "message", "Push pool Collector diterima (" + upserted + " CIF)."));
  }

  @PostMapping("/angsuran/push")
  public ResponseEntity<Map<String, Object>> pushAngsuran(
      @RequestBody EdgeCollectorAngsuranPushRequest request) {
    int upserted = angsuranPushService.upsertAll(request);
    return ResponseEntity.ok(
        Map.of(
            "ok",
            true,
            "upserted",
            upserted,
            "message",
            "Push angsuran Collector diterima (" + upserted + " CIF)."));
  }

  @PostMapping("/pantau/push")
  public ResponseEntity<Map<String, Object>> pushPantau(@RequestBody EdgeCollectorPantauPushRequest request) {
    int upserted = pantauPushService.replaceAll(request);
    return ResponseEntity.ok(
        Map.of(
            "ok",
            true,
            "upserted",
            upserted,
            "message",
            "Push Pantau Collector diterima (" + upserted + " baris)."));
  }

  @GetMapping("/feedback/export")
  public ResponseEntity<EdgeCollectorFeedbackExportResponse> exportFeedback() {
    return ResponseEntity.ok(feedbackExportService.export());
  }

  @PostMapping("/feedback/ack")
  public ResponseEntity<Map<String, Object>> ackFeedback(
      @RequestBody EdgeCollectorFeedbackAckRequest request) {
    int updated = feedbackExportService.acknowledge(request);
    return ResponseEntity.ok(Map.of("ok", true, "updated", updated));
  }
}
