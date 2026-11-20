package com.xentrix.edge.web;

import com.xentrix.edge.service.EdgeOtorisasiDecisionExportService;
import com.xentrix.edge.service.EdgeOtorisasiPushService;
import com.xentrix.edge.web.dto.EdgeOtorisasiConfirmRequest;
import com.xentrix.edge.web.dto.EdgeOtorisasiDecisionAckRequest;
import com.xentrix.edge.web.dto.EdgeOtorisasiDecisionExportResponse;
import com.xentrix.edge.web.dto.EdgeOtorisasiPendingPushRequest;
import com.xentrix.edge.web.dto.EdgeOtorisasiRemoveRequest;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/core/otorisasi")
public class CoreOtorisasiPushController {

  private final EdgeOtorisasiPushService pushService;
  private final EdgeOtorisasiDecisionExportService decisionExportService;

  public CoreOtorisasiPushController(
      EdgeOtorisasiPushService pushService,
      EdgeOtorisasiDecisionExportService decisionExportService) {
    this.pushService = pushService;
    this.decisionExportService = decisionExportService;
  }

  @PostMapping("/pending/push")
  public ResponseEntity<Map<String, Object>> pushPending(
      @RequestBody EdgeOtorisasiPendingPushRequest request) {
    int upserted = pushService.upsertPending(request);
    return ResponseEntity.ok(
        Map.of(
            "ok",
            true,
            "upserted",
            upserted,
            "message",
            "Push pending otorisasi diterima (" + upserted + ")."));
  }

  @PostMapping("/pending/remove")
  public ResponseEntity<Map<String, Object>> removePending(
      @RequestBody EdgeOtorisasiRemoveRequest request) {
    int removed = pushService.removePending(request);
    return ResponseEntity.ok(
        Map.of(
            "ok",
            true,
            "removed",
            removed,
            "message",
            "Hapus pending otorisasi selesai (" + removed + ")."));
  }

  @PostMapping("/confirm")
  public ResponseEntity<Map<String, Object>> confirm(
      @RequestBody EdgeOtorisasiConfirmRequest request) {
    int updated = pushService.confirm(request);
    return ResponseEntity.ok(
        Map.of(
            "ok",
            true,
            "updated",
            updated,
            "message",
            "Konfirmasi otorisasi diterima (" + updated + ")."));
  }

  @GetMapping("/decisions/export")
  public ResponseEntity<EdgeOtorisasiDecisionExportResponse> exportDecisions() {
    return ResponseEntity.ok(decisionExportService.export());
  }

  @PostMapping("/decisions/ack")
  public ResponseEntity<Map<String, Object>> ackDecisions(
      @RequestBody EdgeOtorisasiDecisionAckRequest request) {
    int updated = decisionExportService.acknowledge(request);
    return ResponseEntity.ok(Map.of("ok", true, "updated", updated));
  }
}
